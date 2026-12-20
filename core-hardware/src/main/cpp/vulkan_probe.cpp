#include <jni.h>
#include <vulkan/vulkan.h>
#include <string>
#include <vector>
#include <cstring>

static const char* vendorName(uint32_t vendorId) {
    switch (vendorId) {
        case 0x5143: return "Qualcomm (Adreno)";
        case 0x13B5: return "ARM (Mali)";
        case 0x1010: return "Imagination (PowerVR)";
        case 0x144D: return "Samsung (Xclipse)";
        case 0x10DE: return "NVIDIA";
        case 0x1002: return "AMD";
        case 0x8086: return "Intel";
        default: return "Unknown GPU Vendor";
    }
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_milesmorales_launcher_core_hardware_VulkanNativeProbe_queryPrimaryGpu(
    JNIEnv* env,
    jobject /* thiz */
) {
    VkApplicationInfo appInfo{};
    appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "MilesMoralesHardwareProbe";
    appInfo.apiVersion = VK_API_VERSION_1_3;

    VkInstanceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &appInfo;

    VkInstance instance = VK_NULL_HANDLE;
    VkResult res = vkCreateInstance(&createInfo, nullptr, &instance);
    if (res != VK_SUCCESS || instance == VK_NULL_HANDLE) {
        return env->NewStringUTF("ERROR|vkCreateInstance failed");
    }

    uint32_t deviceCount = 0;
    vkEnumeratePhysicalDevices(instance, &deviceCount, nullptr);
    if (deviceCount == 0) {
        vkDestroyInstance(instance, nullptr);
        return env->NewStringUTF("ERROR|No Vulkan physical devices reported");
    }

    std::vector<VkPhysicalDevice> devices(deviceCount);
    vkEnumeratePhysicalDevices(instance, &deviceCount, devices.data());

    VkPhysicalDeviceProperties props{};
    vkGetPhysicalDeviceProperties(devices[0], &props);

    uint32_t extCount = 0;
    vkEnumerateDeviceExtensionProperties(devices[0], nullptr, &extCount, nullptr);
    std::vector<VkExtensionProperties> exts(extCount);
    vkEnumerateDeviceExtensionProperties(devices[0], nullptr, &extCount, exts.data());

    bool hasTimeline = false;
    bool hasDescriptorIndexing = false;
    for (const auto& e : exts) {
        if (std::strcmp(e.extensionName, "VK_KHR_timeline_semaphore") == 0) hasTimeline = true;
        if (std::strcmp(e.extensionName, "VK_EXT_descriptor_indexing") == 0) hasDescriptorIndexing = true;
    }

    uint32_t major = VK_API_VERSION_MAJOR(props.apiVersion);
    uint32_t minor = VK_API_VERSION_MINOR(props.apiVersion);
    uint32_t patch = VK_API_VERSION_PATCH(props.apiVersion);

    std::string result = "OK|" +
        std::string(vendorName(props.vendorID)) + "|" +
        std::string(props.deviceName) + "|" +
        std::to_string(major) + "." + std::to_string(minor) + "." + std::to_string(patch) + "|" +
        (props.vendorID == 0x5143 ? "1" : "0") + "|" +
        (hasTimeline ? "1" : "0") + "|" +
        (hasDescriptorIndexing ? "1" : "0");

    vkDestroyInstance(instance, nullptr);
    return env->NewStringUTF(result.c_str());
}
