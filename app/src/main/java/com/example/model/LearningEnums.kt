package com.example.model

enum class DepthLevel(
    val titleTh: String,
    val titleEn: String,
    val descriptionTh: String,
    val promptGuidance: String
) {
    BEGINNER(
        titleTh = "ผู้เริ่มต้น",
        titleEn = "Beginner",
        descriptionTh = "ปูพื้นฐานจากศูนย์ ใช้ภาษาเข้าใจง่ายและตัวอย่างใกล้ตัว",
        promptGuidance = "Explain from first principles using everyday analogies. Define every scientific term immediately in simple Thai with English term in parentheses."
    ),
    SCHOOL(
        titleTh = "มัธยมศึกษา",
        titleEn = "School",
        descriptionTh = "เนื้อหาเข้มข้นระดับมัธยม เชื่อมโยงหลักสูตรและเตรียมสอบ",
        promptGuidance = "Match high-school biology/academic curriculum depth. Emphasize clear definitions, core pathways, cause-and-effect, and Thai + English terminology."
    ),
    UNIVERSITY(
        titleTh = "มหาวิทยาลัย",
        titleEn = "University",
        descriptionTh = "กลไกระดับเซลล์ โมเลกุล เอนไซม์ และทฤษฎีเชิงลึก",
        promptGuidance = "Provide undergraduate university-level rigor. Explain molecular/cellular mechanisms, key enzymes, regulatory steps, and quantitative relationships clearly."
    ),
    ADVANCED(
        titleTh = "บัณฑิตศึกษา",
        titleEn = "Advanced",
        descriptionTh = "วิเคราะห์เชิงวิพากษ์ เชื่อมโยงข้ามสาขาและระเบียบวิธีทดลอง",
        promptGuidance = "Deliver graduate-level synthesis. Discuss experimental methodologies, signaling/regulatory nuance, cross-disciplinary links, and competing models."
    ),
    RESEARCH(
        titleTh = "นักวิจัยและผู้เชี่ยวชาญ",
        titleEn = "Research",
        descriptionTh = "วิเคราะห์หลักฐาน งานวิจัย สถิติ ข้อจำกัด และช่องว่างองค์ความรู้",
        promptGuidance = "Operate as a senior academic researcher and peer reviewer. Critically evaluate experimental evidence, statistical validity, methodological limitations, hypotheses vs established facts, and suggest verifiable database search terms (never fabricate journals or DOIs)."
    );

    companion object {
        fun fromName(raw: String?): DepthLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UNIVERSITY
    }
}

enum class AnswerMode(
    val titleTh: String,
    val shortLabelTh: String,
    val promptGuidance: String
) {
    CONCISE(
        titleTh = "อธิบายสั้นกระชับ",
        shortLabelTh = "สั้นกระชับ",
        promptGuidance = "Keep the explanation concise, structured in clear bullet points, focusing on core takeaways."
    ),
    DETAILED(
        titleTh = "อธิบายละเอียด",
        shortLabelTh = "ละเอียด",
        promptGuidance = "Provide a thorough, structured academic explanation with definitions, mechanisms, comparisons, examples, and key limitations."
    ),
    STEP_BY_STEP(
        titleTh = "สอนทีละขั้นตอน",
        shortLabelTh = "ทีละขั้น",
        promptGuidance = "Teach sequentially step-by-step (Step 1, Step 2, ...) starting from foundation to mechanism, including concrete examples and a brief wrap-up."
    );

    companion object {
        fun fromName(raw: String?): AnswerMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STEP_BY_STEP
    }
}

enum class ChatModule(val titleTh: String, val subtitleTh: String) {
    ASSISTANT("AI Assistant", "ผู้ช่วยเรียนรู้ทุกวิชา"),
    BIOLOGY("Biology AI", "ผู้เชี่ยวชาญชีววิทยา 14 สาขา"),
    RESEARCH("Research Assistant", "วิเคราะห์บทความและงานวิจัย");

    companion object {
        fun fromName(raw: String?): ChatModule =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ASSISTANT
    }
}

enum class BiologyDomain(val titleEn: String, val titleTh: String) {
    GENERAL("General Biology", "ชีววิทยาบูรณาการ"),
    CELL_BIOLOGY("Cell Biology", "ชีววิทยาของเซลล์"),
    MOLECULAR_BIOLOGY("Molecular Biology", "อณูชีววิทยา"),
    GENETICS("Genetics", "พันธุศาสตร์"),
    BOTANY("Botany", "พฤกษศาสตร์"),
    ZOOLOGY("Zoology", "สัตววิทยา"),
    ECOLOGY("Ecology", "นิเวศวิทยา"),
    EVOLUTION("Evolution", "วิวัฒนาการ"),
    HUMAN_PHYSIOLOGY("Human Physiology", "สรีรวิทยามนุษย์"),
    MICROBIOLOGY("Microbiology", "จุลชีววิทยา"),
    BIOCHEMISTRY("Biochemistry", "ชีวเคมี"),
    BIOTECHNOLOGY("Biotechnology", "เทคโนโลยีชีวภาพ"),
    BIOINFORMATICS("Bioinformatics", "ชีวสารสนเทศศาสตร์"),
    PLANT_SCIENCE("Plant Science", "พืชศาสตร์"),
    GENOMICS("Genomics", "จีโนมิกส์");

    companion object {
        val coreFourteen: List<BiologyDomain> = entries.filter { it != GENERAL }
        fun fromName(raw: String?): BiologyDomain =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GENERAL
    }
}

enum class VisualType(val labelTh: String) {
    NONE("ข้อความ"),
    DIAGRAM("แผนภาพโครงสร้าง/กลไก"),
    FLOWCHART("แผนผังขั้นตอน (Flowchart)"),
    COMPARISON("ตารางเปรียบเทียบ"),
    CHART("กราฟข้อมูลการทดลอง");

    companion object {
        fun fromName(raw: String?): VisualType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class MemoryLayer(val titleTh: String, val descriptionTh: String) {
    LONG_TERM("Long-term Memory", "ความสนใจ เป้าหมาย และระดับการศึกษา"),
    LEARNING("Learning Memory", "วิชาที่เรียน หัวข้อที่จบ และจุดที่ควรทบทวน"),
    KNOWLEDGE("Knowledge Memory", "องค์ความรู้และสรุปบทสนทนาสำคัญ");

    companion object {
        fun fromName(raw: String?): MemoryLayer =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: LEARNING
    }
}

enum class ScheduleCategory(val titleTh: String) {
    CLASS("ตารางเรียน"),
    STUDY("อ่านหนังสือ"),
    ACTIVITY("กิจกรรม"),
    EXAM("วันสอบ"),
    DEADLINE("กำหนดส่งงาน");

    companion object {
        fun fromName(raw: String?): ScheduleCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: STUDY
    }
}

enum class PlanPriority(val titleTh: String) {
    HIGH("สำคัญมาก"),
    MEDIUM("ปานกลาง"),
    LOW("ทบทวนเสริม");

    companion object {
        fun fromName(raw: String?): PlanPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class ServiceTier(val labelTh: String) {
    FREE("Free"),
    PREMIUM("Premium");

    companion object {
        fun fromName(raw: String?): ServiceTier =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FREE
    }
}
