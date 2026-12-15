package com.zelnix.ai.domain.phone

data class AppInfo(val label: String, val packageName: String)

/** [label] is the kind of number, such as "Mobile" or "Work". It may be blank. */
data class PhoneEntry(val number: String, val label: String)

data class ContactInfo(val id: String, val name: String, val numbers: List<PhoneEntry>)

sealed interface ContactLookup {
    data class Results(val contacts: List<ContactInfo>) : ContactLookup
    data object NotAllowed : ContactLookup
    data class Unavailable(val reason: String) : ContactLookup
}

sealed interface LaunchOutcome {
    /** Android accepted the request. It may still block the screen from appearing. */
    data object Launched : LaunchOutcome

    /** [reason] is safe to show. */
    data class Unavailable(val reason: String) : LaunchOutcome
}

data class DeviceInfo(
    val manufacturer: String,
    val model: String,
    val androidRelease: String,
    val sdk: Int,
    val batteryPercent: Int?,
    val charging: Boolean?,
    val storageFreeBytes: Long?,
    val storageTotalBytes: Long?
)
