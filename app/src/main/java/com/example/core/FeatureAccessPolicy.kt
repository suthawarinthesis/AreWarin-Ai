package com.example.core

import com.example.model.ServiceTier

data class TierQuotaConfig(
    val tier: ServiceTier,
    val titleTh: String,
    val subtitleTh: String,
    val dailyAiMessages: Int,
    val dailyVisionAnalyses: Int,
    val dailyVisualDiagrams: Int,
    val researchAssistantEnabled: Boolean,
    val advancedMemoryEnabled: Boolean,
    val highlightsTh: List<String>
)

/**
 * Centralized Feature Access & Usage Limit policy for AreWarin AI's Hybrid Model.
 * Pricing is intentionally omitted until verified unit-cost analysis is configured.
 */
object FeatureAccessPolicy {
    val freeConfig = TierQuotaConfig(
        tier = ServiceTier.FREE,
        titleTh = "Free — แผนการเรียนรู้พื้นฐาน",
        subtitleTh = "ครบทุกโมดูลหลักสำหรับเริ่มต้นเรียนรู้ทุกวัน",
        dailyAiMessages = 40,
        dailyVisionAnalyses = 10,
        dailyVisualDiagrams = 12,
        researchAssistantEnabled = true,
        advancedMemoryEnabled = true,
        highlightsTh = listOf(
            "AI Learning Assistant และ Biology Intelligence ครบ 14 สาขา",
            "AI Teaching Studio ห้องเรียนทีละขั้นตอนพร้อมบันทึกความคืบหน้า",
            "Visual Learning Engine (แผนภาพอินเทอร์แอกทีฟและ Flowchart)",
            "Smart Study Planner + Smart Timetable เชื่อมต่อกัน",
            "My Learning Memory คัดกรองความจำส่วนบุคคล"
        )
    )

    val premiumConfig = TierQuotaConfig(
        tier = ServiceTier.PREMIUM,
        titleTh = "Premium — แผนวิชาการและวิจัยขั้นสูง",
        subtitleTh = "ขยายโควตารายวันและรองรับงานวิจัยเข้มข้น (ไม่ระบุราคาจนกว่าจะมีข้อมูลต้นทุนจริง)",
        dailyAiMessages = 250,
        dailyVisionAnalyses = 60,
        dailyVisualDiagrams = 80,
        researchAssistantEnabled = true,
        advancedMemoryEnabled = true,
        highlightsTh = listOf(
            "โควตาสนทนาและวิเคราะห์ภาพ/กราฟการทดลองเพิ่มเติมสูงขึ้น",
            "Biology Research Assistant เชิงลึก เปรียบเทียบงานวิจัยหลายฉบับ",
            "Visual Learning Engine + AI Scientific Illustration โควตาสูงขึ้น",
            "ระบบความจำและการวางแผนการเรียนระยะยาวขั้นสูง"
        )
    )

    fun configFor(tier: ServiceTier): TierQuotaConfig = when (tier) {
        ServiceTier.FREE -> freeConfig
        ServiceTier.PREMIUM -> premiumConfig
    }
}
