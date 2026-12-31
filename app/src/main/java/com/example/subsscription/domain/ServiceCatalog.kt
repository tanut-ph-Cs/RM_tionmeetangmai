package com.example.subsscription.domain

/**
 * รายการบริการที่รู้จัก — package name ต้องตรวจกับแอปจริง/Play Store ก่อนใช้จริง (สรุปเค้าโครง ข้อ 7)
 * ชื่อแบรนด์ไม่ใช่ข้อความ UI ที่ต้องแปล จึงเก็บในโค้ดได้
 */
data class CatalogService(
    val id: String,
    val displayName: String,
    val category: ServiceCategory,
    /** null = ไม่มีแอป Android จึงนับเวลาใช้งานอัตโนมัติไม่ได้ */
    val packageName: String?,
    val aliases: List<String> = emptyList(),
)

object ServiceCatalog {
    val all: List<CatalogService> = listOf(
        CatalogService("netflix", "Netflix", ServiceCategory.VIDEO, "com.netflix.mediaclient"),
        CatalogService("disney", "Disney+", ServiceCategory.VIDEO, "com.disney.disneyplus",
            listOf("disney plus", "disney+ hotstar")),
        CatalogService("prime", "Prime Video", ServiceCategory.VIDEO, "com.amazon.avod.thirdpartyclient",
            listOf("amazon prime video", "primevideo")),
        CatalogService("wetv", "WeTV", ServiceCategory.VIDEO, "com.tencent.qqlivei18n"),
        CatalogService("iqiyi", "iQIYI", ServiceCategory.VIDEO, "com.iqiyi.i18n"),
        CatalogService("viu", "Viu", ServiceCategory.VIDEO, "com.vuclip.viu"),
        CatalogService("youtube", "YouTube Premium", ServiceCategory.VIDEO, "com.google.android.youtube"),
        CatalogService("trueid", "TrueID", ServiceCategory.VIDEO, "com.tdcm.trueidapp", listOf("trueid+")),
        CatalogService("bilibili", "Bilibili", ServiceCategory.VIDEO, "com.bstar.intl", listOf("bstation")),
        CatalogService("crunchyroll", "Crunchyroll", ServiceCategory.VIDEO, "com.crunchyroll.crunchyroid"),
        CatalogService("gdrive", "Google One / Drive", ServiceCategory.STORAGE, "com.google.android.apps.docs",
            listOf("google one", "google drive")),
        CatalogService("m365", "Microsoft 365", ServiceCategory.STORAGE, "com.microsoft.office.officehubrow",
            listOf("office 365")),
        CatalogService("onedrive", "OneDrive", ServiceCategory.STORAGE, "com.microsoft.skydrive"),
        // ไม่ใส่ "icloud" เฉย ๆ เป็นชื่ออื่น เพราะท้ายใบเสร็จ Apple ของบริการอื่นอาจมีคำนี้
        CatalogService("icloud", "iCloud+", ServiceCategory.STORAGE, null,
            listOf("icloud storage", "พื้นที่จัดเก็บข้อมูล icloud")),
        CatalogService("chatgpt", "ChatGPT", ServiceCategory.AI, "com.openai.chatgpt",
            listOf("chatgpt plus", "openai")),
        CatalogService("claude", "Claude", ServiceCategory.AI, "com.anthropic.claude",
            listOf("claude pro", "anthropic")),
        CatalogService("gemini", "Gemini", ServiceCategory.AI, "com.google.android.apps.bard",
            listOf("gemini advanced", "google ai pro")),
    )

    /** หาบริการที่ผู้ใช้บันทึกไว้ — เทียบ package ก่อน ถ้าไม่มี package เทียบชื่อ (ไม่ให้บริการที่พิมพ์เองไปตรงกับตัวที่ไม่มีแอป) */
    fun find(name: String, packageName: String?): CatalogService? =
        if (packageName != null) all.firstOrNull { it.packageName == packageName }
        else all.firstOrNull { it.displayName.equals(name.trim(), ignoreCase = true) }

    fun enabled(categories: Set<ServiceCategory> = StudyConfig.ENABLED_CATEGORIES) =
        all.filter { it.category in categories }
}
