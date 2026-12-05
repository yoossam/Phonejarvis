package com.jarvis.phone

/**
 * 📌 챙길 안내 (2026-12-05 선생님: 연수원·교육청이 대표번호 [Web발신] 으로 보낸 '설문 응답 ○일까지' 안내가 요약에 안 들어감).
 *
 * 대표번호(010 아님)·[Web발신] 문자는 업체 알림으로 보고 건수만 남기는데(BriefingComposer.isAutomated, 11-23 광고·택배 때문),
 * 그 가운데 **해야 할 일과 날짜가 함께 있는 안내**는 AI 없이 한 줄로 건져 맨 위에 보인다(⭐ 키워드 알림과 같은 꼴).
 * 광고·택배·결제·인증번호·은행·큰 회사 이름은 그대로 뺀다. 안드로이드에 기대지 않는 순수 규칙이라 시험할 수 있다.
 */
object Notice {
    const val HEAD = "📌 챙길 안내"

    /** 해야 할 일(제출·응답·회신·신청·등록·참석·확인 부탁·기한·마감·반드시) */
    private val ACTION = Regex("(제출|응답|회신|신청|등록|참석|기한|마감|반드시|확인 ?(부탁|바랍)|작성 ?(부탁|바랍)|서명)")
    /** 날짜: '12. 9.(수)'·'12/9'·'12월 9일'·'오늘·내일·모레' */
    private val DATE = Regex("(\\d{1,2}\\s*월\\s*\\d{1,2}\\s*일|\\b\\d{1,2}\\s*[./]\\s*\\d{1,2}\\s*\\.?(\\s*\\([월화수목금토일]\\))?|오늘|내일|모레)")
    /** 마감 꼴: 날짜(+요일·시각) 바로 뒤 '까지' — 없으면 '기한·마감' 뒤 날짜 */
    private val DUE = Regex("((\\d{1,2}\\s*월\\s*\\d{1,2}\\s*일|\\d{1,2}\\s*[./]\\s*\\d{1,2}\\s*\\.?)(\\s*\\([월화수목금토일]\\))?(\\s*(오전|오후)?\\s*\\d{1,2}\\s*(:\\s*\\d{2}|시))?)\\s*까지")
    private val DUE_AFTER = Regex("(기한|마감)\\s*[:：]?\\s*((\\d{1,2}\\s*월\\s*\\d{1,2}\\s*일|\\d{1,2}\\s*[./]\\s*\\d{1,2}\\s*\\.?)(\\s*\\([월화수목금토일]\\))?(\\s*(오전|오후)?\\s*\\d{1,2}\\s*(:\\s*\\d{2}|시))?)")
    /** 장사·금융·본인 확인 말 — 하나라도 있으면 챙길 안내가 아님 */
    private val COMMERCE = Regex("(주문|배송|결제|승인|출고|운송장|택배|쿠폰|포인트|적립|할인|인증번호|비밀번호|예약번호|청구|납부|연체|대출|카드|잔액|입금|출금|이체)")

    /** 업체·자동 알림으로 걸러질 1:1 이면서 할 일과 날짜가 있는 안내인가 */
    fun isNotice(n: NotiItem): Boolean {
        if (n.room.isNotEmpty() || n.text.isBlank()) return false
        if (!BriefingComposer.isAutomated(n) || BriefingComposer.isBot(n)) return false   // 사람이 보낸 말은 원래대로 요약에
        if (AdFilter.isAd(n.title, n.text) || AdFilter.isBusinessName(n.title) || Briefings.isBusinessMms(n.text)) return false
        val t = n.text
        if (COMMERCE.containsMatchIn(t)) return false
        return ACTION.containsMatchIn(t) && DATE.containsMatchIn(t)
    }

    /** 마감 말(없으면 null): '12. 9.(수) 22:00' */
    fun due(text: String): String? {
        val flat = text.replace('\n', ' ')
        val m = DUE.findAll(flat).lastOrNull()?.groupValues?.get(1) ?: DUE_AFTER.find(flat)?.groupValues?.get(2) ?: return null
        return m.replace(Regex("\\s{2,}"), " ").trim()
    }

    private val HEADER = Regex("^\\s*\\[(Web발신|제목없음|국외발신|국제발신)]\\s*")
    /** 안내 제목: 머리([Web발신]·[제목없음])를 뗀 첫 줄(없으면 첫 문장), 50자 */
    fun subject(text: String): String {
        var t = text.replace("\r", "")
        t = t.replace(Regex("<제목:\\s*([^>]*)>"), "$1\n")
        while (HEADER.containsMatchIn(t)) t = HEADER.replaceFirst(t, "")
        val first = t.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return ""
        val s = first.replace(Regex("\\s{2,}"), " ")
        return if (s.length <= 50) s else s.take(49).trimEnd() + "…"
    }

    /** 요약 맨 위 칸(없으면 "") — 같은 안내(재발송)는 한 번 */
    fun section(items: List<NotiItem>): String {
        val hits = items.filter(::isNotice).distinctBy { subject(it.text) }.takeLast(10).reversed()
        if (hits.isEmpty()) return ""
        val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.KOREA)
        return buildString {
            append("$HEAD (${hits.size}건)\n")
            hits.forEach { n -> append("- ${fmt.format(n.time)} ${n.title.trim()}: ${line(n)}\n") }
        }
    }

    /** 한 줄: '제목 — ⏰ 12. 9.(수) 22:00까지' */
    fun line(n: NotiItem): String = subject(n.text) + (due(n.text)?.let { " — ⏰ ${it}까지" } ?: "")

    /** 그날 요약들의 📌 챙길 안내 줄(같은 줄은 한 번, 최근 것부터 10개) — 하루 정리용 */
    fun lines(briefings: List<Briefing>): List<String> = briefings.flatMap { b ->
        b.text.split(Regex("\\n\\s*\\n")).filter { it.trimStart().startsWith(HEAD) }
            .flatMap { blk -> blk.lines().filter { it.startsWith("- ") } }
    }.distinct().takeLast(10).reversed()
}
