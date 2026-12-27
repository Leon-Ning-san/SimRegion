package dev.simregion.app.core.compat;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Instrumentation;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PersistableBundle;
import android.os.SystemClock;
import android.telephony.CarrierConfigManager;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.util.Log;

import org.json.JSONObject;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Short-lived instrumentation running under SimRegion's package identity.
 * Strictly writes ONLY transient sim_country_iso_override_string (persistent = false),
 * never passes null, and returns structured JSON payloads.
 */
public final class CarrierConfigInstrumentation extends Instrumentation {
    private static final String TAG = "SimRegionInstrument";

    public static final String ARG_ACTION = "action";
    public static final String ARG_SUB_ID = "sub_id";
    public static final String ARG_COUNTRY_ISO = "country_iso";
    public static final String ARG_OPERATOR_NUMERIC = "expected_operator_numeric";

    public static final String ACTION_PROBE = "probe";
    public static final String ACTION_APPLY_TRANSIENT = "apply_transient";
    public static final String ACTION_RESTORE_TRANSIENT = "restore_transient";

    public static final String RESULT_PAYLOAD_B64 = "sr_payload_b64";
    public static final String RESULT_ERROR_B64 = "sr_error_b64";

    private static final String KEY_COUNTRY_ISO = "sim_country_iso_override_string";
    private static final long RELOAD_WAIT_MILLIS = 6000L;

    private Bundle arguments;

    @Override
    public void onCreate(Bundle arguments) {
        this.arguments = arguments == null ? Bundle.EMPTY : new Bundle(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        int resultCode = Activity.RESULT_CANCELED;
        String stage = "delegate_permissions";
        try {
            requestDelegatedPhonePermissions();

            String action = arguments.getString(ARG_ACTION, ACTION_PROBE);
            stage = action;
            Log.i(TAG, "Running CarrierConfig action=" + action);

            JSONObject payload = new JSONObject();
            payload.put("action", action);
            payload.put("apiLevel", Build.VERSION.SDK_INT);

            if (ACTION_PROBE.equals(action)) {
                Method method = findOverrideMethod();
                payload.put("ok", true);
                payload.put("instrumentationUid", android.os.Process.myUid());
                payload.put("carrierConfigMethod", formatSignature(method));
                payload.put("message", "Runtime probe verified");
            } else {
                int subId = parseIntArgument(arguments.get(ARG_SUB_ID), -1);
                if (subId < 0) {
                    throw new IllegalArgumentException("Invalid subId: " + subId);
                }

                Context targetContext = getTargetContext();
                CarrierConfigManager carrierConfig =
                        targetContext.getSystemService(CarrierConfigManager.class);
                if (carrierConfig == null) {
                    throw new IllegalStateException("CarrierConfigManager service unavailable");
                }

                String expectedNumeric = arguments.getString(ARG_OPERATOR_NUMERIC, "");
                TelephonyManager telephony = targetContext.getSystemService(TelephonyManager.class);
                String actualNumeric = telephony == null
                        ? ""
                        : telephony.createForSubscriptionId(subId).getSimOperator();
                if (!expectedNumeric.matches("[0-9]{5,6}")
                        || !expectedNumeric.equals(actualNumeric)) {
                    throw new IllegalStateException(
                            "SIM operator numeric mismatch before write (expected="
                                    + expectedNumeric + ", actual=" + actualNumeric + ")"
                    );
                }

                String iso = normalizeStrictIso(arguments.getString(ARG_COUNTRY_ISO, ""));
                PersistableBundle bundle = new PersistableBundle();
                bundle.putString(KEY_COUNTRY_ISO, iso);

                if (ACTION_APPLY_TRANSIENT.equals(action)) {
                    boolean reloadObserved = writeAndAwaitReload(carrierConfig, subId, bundle);
                    payload.put("ok", true);
                    payload.put("subId", subId);
                    payload.put("countryIso", iso);
                    payload.put("reloadObserved", reloadObserved);
                    payload.put("message", reloadObserved
                            ? "Transient SIM country ISO applied and reload confirmed"
                            : "Transient SIM country ISO written (reload broadcast timed out)");
                } else if (ACTION_RESTORE_TRANSIENT.equals(action)) {
                    boolean reloadObserved = writeAndAwaitReload(carrierConfig, subId, bundle);
                    payload.put("ok", true);
                    payload.put("subId", subId);
                    payload.put("countryIso", iso);
                    payload.put("reloadObserved", reloadObserved);
                    payload.put("message", reloadObserved
                            ? "SIM country ISO restored without clearing other overrides"
                            : "SIM country ISO restore written (awaiting Telephony verification)");
                } else {
                    throw new IllegalArgumentException("Unsupported action: " + action);
                }
            }

            result.putString("payload", payload.toString());
            resultCode = Activity.RESULT_OK;
        } catch (Throwable failure) {
            if (failure instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            result.putString("error", describeFailure(stage, failure));
            Log.e(TAG, "Failed at stage=" + stage, failure);
        } finally {
            encodeResult(result);
            finish(resultCode, result);
        }
    }

    private void requestDelegatedPhonePermissions() throws InterruptedException {
        String token = arguments.getString(PermissionHandshake.ARG_TOKEN, "");
        if (!token.matches("[a-zA-Z0-9-]{32,64}")) {
            throw new IllegalArgumentException("Missing or malformed permission handshake token");
        }
        Bundle status = new Bundle();
        status.putString(
                PermissionHandshake.STATUS_KEY,
                token + ":" + android.os.Process.myUid()
        );
        sendStatus(0, status);

        Context targetContext = getTargetContext();
        PermissionHandshake.awaitPermissions(
                () -> targetContext.checkSelfPermission(Manifest.permission.MODIFY_PHONE_STATE)
                        == PackageManager.PERMISSION_GRANTED
                        && targetContext.checkSelfPermission(Manifest.permission.READ_PHONE_STATE)
                        == PackageManager.PERMISSION_GRANTED,
                SystemClock::uptimeMillis,
                Thread::sleep
        );
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    private boolean writeAndAwaitReload(
            CarrierConfigManager manager,
            int subId,
            PersistableBundle values
    ) throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        BroadcastReceiver receiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                int changedSubId = intent.getIntExtra(
                        CarrierConfigManager.EXTRA_SUBSCRIPTION_INDEX,
                        SubscriptionManager.INVALID_SUBSCRIPTION_ID
                );
                if (changedSubId == subId) {
                    latch.countDown();
                }
            }
        };

        Context targetContext = getTargetContext();
        IntentFilter filter = new IntentFilter(CarrierConfigManager.ACTION_CARRIER_CONFIG_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            targetContext.registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED);
        } else {
            targetContext.registerReceiver(receiver, filter);
        }

        try {
            invokeTransientOverride(manager, subId, values);
            return latch.await(RELOAD_WAIT_MILLIS, TimeUnit.MILLISECONDS);
        } finally {
            try {
                targetContext.unregisterReceiver(receiver);
            } catch (Throwable ignored) {
                // Process teardown follows immediately.
            }
        }
    }

    private static void invokeTransientOverride(
            CarrierConfigManager manager,
            int subId,
            PersistableBundle values
    ) throws Exception {
        Method method = findOverrideMethod();
        try {
            if (method.getParameterCount() == 3) {
                // Hard-coded false: SimRegion strictly forbids persistent CarrierConfig overrides.
                method.invoke(manager, subId, values, false);
            } else {
                method.invoke(manager, subId, values);
            }
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw new RuntimeException(cause);
        }
    }

    @SuppressLint("BlockedPrivateApi")
    private static Method findOverrideMethod() throws NoSuchMethodException {
        try {
            return CarrierConfigManager.class.getDeclaredMethod(
                    "overrideConfig", int.class, PersistableBundle.class, boolean.class
            );
        } catch (NoSuchMethodException ignored) {
            return CarrierConfigManager.class.getDeclaredMethod(
                    "overrideConfig", int.class, PersistableBundle.class
            );
        }
    }

    private static String normalizeStrictIso(String raw) {
        String normalized = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        if (!normalized.matches("[a-z]{2}")) {
            throw new IllegalArgumentException("Country ISO must be exactly two ASCII letters");
        }
        return normalized;
    }

    static int parseIntArgument(Object value, int fallback) {
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    private static String formatSignature(Method method) {
        StringBuilder sb = new StringBuilder(method.getName()).append('(');
        Class<?>[] types = method.getParameterTypes();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(types[i].getSimpleName());
        }
        return sb.append(')').toString();
    }

    private static String describeFailure(String stage, Throwable error) {
        return stage + ": " + error.getClass().getSimpleName()
                + (error.getMessage() == null ? "" : ": " + error.getMessage());
    }

    private static void encodeResult(Bundle result) {
        encodeField(result, "payload", RESULT_PAYLOAD_B64);
        encodeField(result, "error", RESULT_ERROR_B64);
    }

    private static void encodeField(Bundle result, String key, String targetKey) {
        String value = result.getString(key);
        if (value == null) return;
        result.putString(
                targetKey,
                Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8))
        );
    }
}
