# Keep JNI entry points invoked by native libvulkan_probe.so
-keep class com.milesmorales.launcher.core.hardware.VulkanNativeProbe {
    native <methods>;
}
