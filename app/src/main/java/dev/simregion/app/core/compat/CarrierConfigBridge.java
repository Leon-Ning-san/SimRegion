package dev.simregion.app.core.compat;

import android.Manifest;
import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import dev.simregion.app.BuildConfig;

/**
 * Shell-side bridge invoked inside the Shizuku UserService.
 * Launches short-lived instrumentation with --no-restart and delegates ONLY
 * MODIFY_PHONE_STATE + READ_PHONE_STATE to this package's UID after token handshake.
 */
public final class CarrierConfigBridge {
    private static final String AM_PATH = "/system/bin/am";
    private static final String INSTRUMENTATION_CLASS =
            "dev.simregion.app.core.compat.CarrierConfigInstrumentation";
    private static final String RESULT_PREFIX = "INSTRUMENTATION_RESULT: ";
    private static final String CODE_PREFIX = "INSTRUMENTATION_CODE: ";
    private static final long TIMEOUT_SECONDS = 25L;
    private static final int MAX_OUTPUT_CHARS = 16_384;

    private CarrierConfigBridge() {}

    public static String probeRuntime() throws Exception {
        Bundle args = new Bundle();
        args.putString(CarrierConfigInstrumentation.ARG_ACTION,
                CarrierConfigInstrumentation.ACTION_PROBE);
        return runInstrumentation(args);
    }

    public static String applyTransient(
            int subId,
            String countryIso,
            String expectedOperatorNumeric
    ) throws Exception {
        requireValidSubId(subId);
        Bundle args = new Bundle();
        args.putString(CarrierConfigInstrumentation.ARG_ACTION,
                CarrierConfigInstrumentation.ACTION_APPLY_TRANSIENT);
        args.putInt(CarrierConfigInstrumentation.ARG_SUB_ID, subId);
        args.putString(CarrierConfigInstrumentation.ARG_COUNTRY_ISO, countryIso);
        args.putString(CarrierConfigInstrumentation.ARG_OPERATOR_NUMERIC, expectedOperatorNumeric);
        return runInstrumentation(args);
    }

    public static String restoreTransient(
            int subId,
            String restoreCountryIso,
            String expectedOperatorNumeric
    ) throws Exception {
        requireValidSubId(subId);
        Bundle args = new Bundle();
        args.putString(CarrierConfigInstrumentation.ARG_ACTION,
                CarrierConfigInstrumentation.ACTION_RESTORE_TRANSIENT);
        args.putInt(CarrierConfigInstrumentation.ARG_SUB_ID, subId);
        args.putString(CarrierConfigInstrumentation.ARG_COUNTRY_ISO, restoreCountryIso);
        args.putString(CarrierConfigInstrumentation.ARG_OPERATOR_NUMERIC, expectedOperatorNumeric);
        return runInstrumentation(args);
    }

    private static synchronized String runInstrumentation(Bundle arguments) throws Exception {
        Process process = null;
        try {
            PermissionHandshake.ensureLegacyDelegationAvailable(
                    Build.VERSION.SDK_INT,
                    CarrierConfigBridge::readDelegatedPermissions
            );
            Bundle runArgs = new Bundle(arguments);
            String token = UUID.randomUUID().toString();
            runArgs.putString(PermissionHandshake.ARG_TOKEN, token);

            PermissionHandshake handshake = new PermissionHandshake(
                    token,
                    CarrierConfigBridge::delegatePhonePermissions
            );

            process = new ProcessBuilder(buildCommand(runArgs))
                    .redirectErrorStream(true)
                    .start();

            OutputDrain drain = new OutputDrain(process.getInputStream(), handshake);
            Thread reader = new Thread(drain, "simregion-instrument-drain");
            reader.setDaemon(true);
            reader.start();

            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                reader.join(TimeUnit.SECONDS.toMillis(1));
                handshake.throwIfFailed();
                throw new IllegalStateException(
                        "Instrumentation timed out after " + TIMEOUT_SECONDS + " seconds"
                );
            }
            reader.join(TimeUnit.SECONDS.toMillis(1));
            handshake.throwIfFailed();
            return parseInstrumentationOutput(drain.text(), process.exitValue());
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Instrumentation was interrupted", interrupted);
        } finally {
            if (process != null) {
                process.destroy();
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static List<String> readDelegatedPermissions() throws Exception {
        Object activityManager = service("activity", "android.app.IActivityManager");
        Method getter = Class.forName("android.app.IActivityManager")
                .getMethod("getDelegatedShellPermissions");
        return (List<String>) invoke(getter, activityManager);
    }

    private static void delegatePhonePermissions(int uid) throws Exception {
        Object packageManager = service("package", "android.content.pm.IPackageManager");
        Method getPackagesForUid = Class.forName("android.content.pm.IPackageManager")
                .getMethod("getPackagesForUid", int.class);
        String[] packages = (String[]) invoke(getPackagesForUid, packageManager, uid);
        if (packages == null || !Arrays.asList(packages).contains(BuildConfig.APPLICATION_ID)) {
            throw new SecurityException("Requested UID does not belong to " + BuildConfig.APPLICATION_ID);
        }

        Object activityManager = service("activity", "android.app.IActivityManager");
        Method startDelegate = Class.forName("android.app.IActivityManager")
                .getMethod("startDelegateShellPermissionIdentity", int.class, String[].class);
        invoke(startDelegate, activityManager, uid, new String[]{
                Manifest.permission.MODIFY_PHONE_STATE,
                Manifest.permission.READ_PHONE_STATE
        });
    }

    private static Object service(String serviceName, String interfaceName) throws Exception {
        IBinder binder = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class)
                .invoke(null, serviceName);
        if (binder == null) {
            throw new IllegalStateException("System service unavailable: " + serviceName);
        }
        return Class.forName(interfaceName + "$Stub")
                .getMethod("asInterface", IBinder.class)
                .invoke(null, binder);
    }

    private static Object invoke(Method method, Object target, Object... args) throws Exception {
        try {
            return method.invoke(target, args);
        } catch (InvocationTargetException ex) {
            Throwable cause = ex.getCause();
            if (cause instanceof Exception) {
                throw (Exception) cause;
            }
            throw new RuntimeException(cause);
        }
    }

    static List<String> buildCommand(Bundle arguments) {
        List<String> command = new ArrayList<>();
        Collections.addAll(
                command,
                AM_PATH,
                "instrument",
                "-w",
                "-r",
                "--no-restart",
                "--no-hidden-api-checks",
                "--user",
                "current"
        );
        List<String> keys = new ArrayList<>(arguments.keySet());
        Collections.sort(keys);
        for (String key : keys) {
            Object value = arguments.get(key);
            if (value == null) continue;
            command.add("-e");
            command.add(key);
            command.add(String.valueOf(value));
        }
        command.add(BuildConfig.APPLICATION_ID + "/" + INSTRUMENTATION_CLASS);
        return command;
    }

    public static String parseInstrumentationOutput(String output, int exitCode) {
        String encodedError = resultValue(output, CarrierConfigInstrumentation.RESULT_ERROR_B64);
        if (encodedError != null) {
            throw new IllegalStateException(decodeBase64(encodedError));
        }
        String encodedPayload = resultValue(output, CarrierConfigInstrumentation.RESULT_PAYLOAD_B64);
        Integer resultCode = instrumentationCode(output);
        if (exitCode != 0 || resultCode == null || resultCode != Activity.RESULT_OK
                || encodedPayload == null) {
            throw new IllegalStateException(
                    "Instrumentation failed: exit=" + exitCode
                            + ", code=" + resultCode
                            + ", output=" + compact(output)
            );
        }
        return decodeBase64(encodedPayload);
    }

    private static String resultValue(String output, String key) {
        String prefix = RESULT_PREFIX + key + "=";
        for (String line : lines(output)) {
            if (line.startsWith(prefix)) {
                return line.substring(prefix.length()).trim();
            }
        }
        return null;
    }

    private static Integer instrumentationCode(String output) {
        for (String line : lines(output)) {
            if (!line.startsWith(CODE_PREFIX)) continue;
            try {
                return Integer.valueOf(line.substring(CODE_PREFIX.length()).trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private static String decodeBase64(String encoded) {
        try {
            return new String(Base64.getDecoder().decode(encoded), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException invalid) {
            throw new IllegalStateException("Invalid base64 payload from instrumentation", invalid);
        }
    }

    private static String compact(String output) {
        String normalized = output == null ? "" : output.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 500 ? normalized : normalized.substring(0, 500);
    }

    private static String[] lines(String output) {
        return output == null ? new String[0] : output.split("\\R");
    }

    private static void requireValidSubId(int subId) {
        if (subId < 0) {
            throw new IllegalArgumentException("Invalid subscription ID: " + subId);
        }
    }

    private static final class OutputDrain implements Runnable {
        private final InputStream stream;
        private final PermissionHandshake handshake;
        private final StringBuilder sink = new StringBuilder();
        private final StringBuilder currentLine = new StringBuilder();

        OutputDrain(InputStream stream, PermissionHandshake handshake) {
            this.stream = stream;
            this.handshake = handshake;
        }

        @Override
        public void run() {
            char[] buffer = new char[512];
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                int count;
                while ((count = reader.read(buffer)) != -1) {
                    for (int i = 0; i < count; i++) {
                        char ch = buffer[i];
                        if (ch == '\n') {
                            handshake.acceptLine(currentLine.toString());
                            currentLine.setLength(0);
                        } else if (ch != '\r' && currentLine.length() < MAX_OUTPUT_CHARS) {
                            currentLine.append(ch);
                        }
                    }
                    synchronized (sink) {
                        int remaining = MAX_OUTPUT_CHARS - sink.length();
                        if (remaining > 0) {
                            sink.append(buffer, 0, Math.min(count, remaining));
                        }
                    }
                }
            } catch (Throwable ignored) {
                // Stream closed by subprocess teardown.
            }
        }

        String text() {
            synchronized (sink) {
                return sink.toString();
            }
        }
    }
}
