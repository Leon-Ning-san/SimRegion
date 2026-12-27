# Preserve platform-invoked instrumentation, Shizuku UserService, and AIDL stubs
-keep class dev.simregion.app.core.compat.CarrierConfigInstrumentation { *; }
-keep class dev.simregion.app.core.compat.SimRegionUserService { *; }
-keep class dev.simregion.app.core.compat.InstrumentationHostService { *; }
-keep class dev.simregion.app.core.compat.ISimRegionService** { *; }
