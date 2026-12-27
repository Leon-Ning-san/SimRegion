package dev.simregion.app.core.compat;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.IBinder;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

import org.json.JSONObject;

import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import dev.simregion.app.BuildConfig;
import dev.simregion.app.core.data.GlobalMccTable;
import rikka.shizuku.Shizuku;

/**
 * Serializes CarrierConfig operations, persists per-subscription restore snapshots,
 * enforces SIM identity verification, and resolves global unambiguous MCC restore targets.
 */
public final class CountryOverrideCoordinator {
    private static final String PREFS_NAME = "simregion_restore_v1";
    private static final long BIND_TIMEOUT_SECONDS = 10L;
    private static final Object LOCK = new Object();

    private CountryOverrideCoordinator() {}

    public static boolean hasSnapshot(Context context, int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            return false;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.contains(isoKey(subId)) && prefs.contains(numericKey(subId));
    }

    public static String restoreTarget(Context context, int subId, String operatorNumeric) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)
                || operatorNumeric == null
                || !operatorNumeric.matches("[0-9]{5,6}")) {
            return null;
        }
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String savedIso = prefs.getString(isoKey(subId), null);
        String savedNumeric = prefs.getString(numericKey(subId), null);
        if ((savedIso == null) != (savedNumeric == null)
                || (savedNumeric != null && !savedNumeric.equals(operatorNumeric))) {
            return null;
        }
        try {
            return resolveRestoreIso(operatorNumeric, savedIso);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static JSONObject probe(Context context) throws Exception {
        synchronized (LOCK) {
            String raw = withService(context, ISimRegionService::probeRuntime);
            return new JSONObject(raw);
        }
    }

    public static JSONObject apply(Context context, int subId, String countryIso) throws Exception {
        synchronized (LOCK) {
            requireSubId(subId);
            String target = requireIso(countryIso);
            TelephonyManager phone = phoneFor(context, subId);
            String numeric = requireNumeric(phone.getSimOperator());
            String currentIso = GlobalMccTable.normalizeIso(phone.getSimCountryIso());

            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String originalKey = isoKey(subId);
            String numKey = numericKey(subId);
            String savedNumeric = prefs.getString(numKey, null);

            if (prefs.contains(originalKey) != prefs.contains(numKey)) {
                throw new IllegalStateException("本地还原快照不完整，已中止写入");
            }
            if (savedNumeric != null && !savedNumeric.equals(numeric)) {
                throw new IllegalStateException("检测到该卡槽 SIM 运营商编码已变化，拒绝覆盖旧快照");
            }

            String original = resolveRestoreIso(numeric, currentIso);
            if (original == null) {
                throw new IllegalStateException("无法读取当前有效的 SIM 国家码，无法建立还原快照");
            }
            if (!prefs.contains(originalKey)) {
                boolean saved = prefs.edit()
                        .putString(originalKey, original)
                        .putString(numKey, numeric)
                        .putLong("ts_" + subId, System.currentTimeMillis())
                        .commit();
                if (!saved) {
                    throw new IllegalStateException("写入前无法保存原始国家码快照");
                }
            }

            String raw = withService(context,
                    service -> service.applyCountryIso(subId, target, numeric));
            verifyReportedCountry(phone, target);
            JSONObject json = new JSONObject(raw);
            json.put("verifiedIso", target);
            return json;
        }
    }

    public static JSONObject restore(Context context, int subId) throws Exception {
        synchronized (LOCK) {
            requireSubId(subId);
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            String originalKey = isoKey(subId);
            String numKey = numericKey(subId);
            String savedIso = prefs.getString(originalKey, null);
            String savedNumeric = prefs.getString(numKey, null);

            TelephonyManager phone = phoneFor(context, subId);
            String numeric = requireNumeric(phone.getSimOperator());

            if ((savedIso == null) != (savedNumeric == null)) {
                throw new IllegalStateException("本地还原快照不完整，无法安全还原");
            }
            if (savedNumeric != null && !savedNumeric.equals(numeric)) {
                throw new IllegalStateException("SIM 身份已变更，拒绝套用其他 SIM 卡的还原快照");
            }

            String target = resolveRestoreIso(numeric, savedIso);
            if (target == null) {
                throw new IllegalStateException("无法可靠确定该 SIM 卡的物理国家码，未执行写入");
            }

            JSONObject json;
            if (target.equalsIgnoreCase(phone.getSimCountryIso())) {
                json = new JSONObject();
                json.put("ok", true);
                json.put("action", "restore_transient");
                json.put("subId", subId);
                json.put("countryIso", target);
                json.put("verifiedIso", target);
                json.put("reloadObserved", true);
                json.put("message", "SIM 国家码已为原始值 " + target.toUpperCase(Locale.ROOT));
            } else {
                String raw = withService(context,
                        service -> service.restoreCountryIso(subId, target, numeric));
                verifyReportedCountry(phone, target);
                json = new JSONObject(raw);
                json.put("verifiedIso", target);
            }

            boolean cleaned = prefs.edit()
                    .remove(originalKey)
                    .remove(numKey)
                    .remove("ts_" + subId)
                    .commit();
            if (!cleaned) {
                throw new IllegalStateException("国家码已还原，但清理本地快照失败");
            }
            return json;
        }
    }

    private interface RemoteCall {
        String run(ISimRegionService service) throws Exception;
    }

    private static String withService(Context context, RemoteCall call) throws Exception {
        if (!Shizuku.pingBinder()
                || Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
            throw new IllegalStateException("Shizuku 未运行或尚未授予本应用权限");
        }

        Context app = context.getApplicationContext();
        CountDownLatch hostReady = new CountDownLatch(1);
        AtomicReference<IBinder> hostBinder = new AtomicReference<>();
        ServiceConnection hostConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder binder) {
                hostBinder.set(binder);
                hostReady.countDown();
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                hostBinder.set(null);
            }
        };

        if (!app.bindService(
                new Intent(app, InstrumentationHostService.class),
                hostConnection,
                Context.BIND_AUTO_CREATE
        )) {
            throw new IllegalStateException("无法启动本地 Instrumentation 宿主服务");
        }

        try {
            if (!hostReady.await(BIND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    || hostBinder.get() == null
                    || !hostBinder.get().pingBinder()) {
                throw new IllegalStateException("Instrumentation 宿主服务未就绪");
            }

            CountDownLatch remoteReady = new CountDownLatch(1);
            AtomicReference<ISimRegionService> remote = new AtomicReference<>();
            ServiceConnection remoteConnection = new ServiceConnection() {
                @Override
                public void onServiceConnected(ComponentName name, IBinder binder) {
                    remote.set(ISimRegionService.Stub.asInterface(binder));
                    remoteReady.countDown();
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    remote.set(null);
                }
            };

            Shizuku.UserServiceArgs args = new Shizuku.UserServiceArgs(
                    new ComponentName(BuildConfig.APPLICATION_ID, SimRegionUserService.class.getName())
            )
                    .daemon(false)
                    .processNameSuffix("simregion_bridge")
                    .debuggable(BuildConfig.DEBUG)
                    .version(BuildConfig.VERSION_CODE);

            boolean bound = false;
            try {
                Shizuku.bindUserService(args, remoteConnection);
                bound = true;
                if (!remoteReady.await(BIND_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        || remote.get() == null
                        || !remote.get().asBinder().pingBinder()) {
                    throw new IllegalStateException("Shizuku UserService 未能在超时内就绪");
                }
                String result = call.run(remote.get());
                if (result == null || result.startsWith("ERROR:")) {
                    throw new IllegalStateException(
                            result == null ? "CarrierConfig 未返回结果" : result
                    );
                }
                return result;
            } finally {
                if (bound) {
                    try {
                        Shizuku.unbindUserService(args, remoteConnection, false);
                    } catch (Throwable ignored) {
                    }
                }
            }
        } finally {
            app.unbindService(hostConnection);
        }
    }

    private static void verifyReportedCountry(TelephonyManager phone, String expectedIso)
            throws InterruptedException {
        for (int attempt = 0; attempt < 8; attempt++) {
            if (expectedIso.equalsIgnoreCase(phone.getSimCountryIso())) {
                return;
            }
            Thread.sleep(250L);
        }
        throw new IllegalStateException(
                "CarrierConfig 写入已完成，但系统报告的国家码尚未变为 "
                        + expectedIso.toUpperCase(Locale.ROOT) + "，已保留还原快照"
        );
    }

    private static TelephonyManager phoneFor(Context context, int subId) {
        TelephonyManager manager = context.getSystemService(TelephonyManager.class);
        if (manager == null) {
            throw new IllegalStateException("TelephonyManager 不可用");
        }
        return manager.createForSubscriptionId(subId);
    }

    private static void requireSubId(int subId) {
        if (!SubscriptionManager.isValidSubscriptionId(subId)) {
            throw new IllegalArgumentException("无效的订阅 ID：" + subId);
        }
    }

    public static String requireIso(String iso) {
        String normalized = iso == null ? "" : iso.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z]{2}")) {
            throw new IllegalArgumentException("国家码必须为两位英文字母");
        }
        return normalized;
    }

    public static String requireNumeric(String numeric) {
        if (numeric == null || !numeric.matches("[0-9]{5,6}")) {
            throw new IllegalStateException("无法读取有效的 SIM 运营商数字编码（MCC+MNC）");
        }
        return numeric;
    }

    /**
     * Global unambiguous MCC-first resolution:
     * 1. If the physical SIM's MCC maps unambiguously to a single ISO 3166-1 code (GlobalMccTable),
     *    use that physical ISO even if the SIM ISO was already spoofed prior to installation.
     * 2. Otherwise, use the locally recorded snapshot ISO if present; never guess for multi-territory MCCs.
     */
    public static String resolveRestoreIso(String operatorNumeric, String savedIso) {
        String numeric = requireNumeric(operatorNumeric);
        String strictPhysical = GlobalMccTable.strictCountryIsoForOperator(numeric);
        if (strictPhysical != null) {
            return strictPhysical;
        }
        return savedIso == null ? null : requireIso(savedIso);
    }

    private static String isoKey(int subId) {
        return "iso_" + subId;
    }

    private static String numericKey(int subId) {
        return "numeric_" + subId;
    }
}
