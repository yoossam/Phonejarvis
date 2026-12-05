package com.jarvis.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 📌 챙길 안내(2026-12-05): 대표번호 [Web발신] 기관 안내 중 할 일+날짜가 있는 것만 건진다. 번호·이름은 꾸민 것 */
class NoticeTest {
    private val sms = "com.samsung.android.messaging"
    private fun n(title: String, text: String, pkg: String = sms) = NotiItem(1, pkg, "메시지", title, text, 1_000_000L)

    private val training = """[제목없음]
[Web발신]
[OO연수원] 「AI 수업 역량 강화 연수」 대상자 확정 안내

안녕하세요. OO연수원입니다.
2. 1.(월)~2. 3.(수) 진행되는 연수 대상자 확정 안내 메일을 발송하였습니다.
원활한 연수 운영을 위해 아래 설문에 반드시 응답해 주시기 바랍니다.
- 설문 링크: https://example.com/s
- 제출 기한: 12. 9.(수) 22:00까지
문의: 담당 연구원(02-000-0000)"""

    @Test fun `대표번호 웹 문자 기관 안내는 건진다`() {
        val x = n("02-000-0000", training)
        assertTrue("원래는 업체 알림으로 걸러지던 것", BriefingComposer.isAutomated(x))
        assertTrue(Notice.isNotice(x))
        assertEquals("[OO연수원] 「AI 수업 역량 강화 연수」 대상자 확정 안내", Notice.subject(training))
        assertEquals("12. 9.(수) 22:00", Notice.due(training))
        val sec = Notice.section(listOf(x))
        assertTrue(sec, sec.startsWith("📌 챙길 안내 (1건)"))
        assertTrue(sec, "⏰ 12. 9.(수) 22:00까지" in sec)
    }

    @Test fun `재발송은 한 번만`() {
        assertEquals(1, Notice.section(listOf(n("02-000-0000", training), n("02-000-0000", training).copy(id = 2, time = 2_000_000L))).lines().count { it.startsWith("- ") })
    }

    @Test fun `택배·결제·인증번호·광고·은행은 건지지 않는다`() {
        listOf(
            n("1588-0000", "[Web발신]\n[CJ대한통운_배송완료] 고객님의 상품이 12월 9일 배송 완료되었습니다. 수령 확인 부탁드립니다"),
            n("1644-0000", "[Web발신]\n[OO카드] 12/9 결제 승인 52,000원 확인 바랍니다"),
            n("1600-0000", "[Web발신]\n인증번호 [123456] 를 3분 안에 입력해 주세요. 오늘까지 유효"),
            n("080-000-0000", "(광고) 12월 9일까지 신청하면 할인! 무료수신거부 080-000-0000"),
            n("IBK기업은행", "12월 9일까지 서류 제출 바랍니다"),
        ).forEach { assertFalse(it.text, Notice.isNotice(it)) }
    }

    @Test fun `할 일이나 날짜가 없으면 건지지 않는다`() {
        assertFalse(Notice.isNotice(n("02-000-0000", "[Web발신]\n[OO교육청] 겨울방학 안전 수칙을 안내드립니다.")))
        assertFalse(Notice.isNotice(n("02-000-0000", "[Web발신]\n[OO교육청] 설문에 응답해 주셔서 감사합니다.")))
    }

    @Test fun `사람이 보낸 말과 단톡방 말은 원래대로(여기서 건지지 않음)`() {
        assertFalse(Notice.isNotice(n("010-0000-0000", "선생님 12월 9일까지 서류 제출해도 될까요?")))
        assertFalse(Notice.isNotice(NotiItem(1, "com.kakao.talk", "카카오톡", "김", "[Web발신] 12. 9.까지 제출 바랍니다", 1L, "학년방")))
    }

    @Test fun `하루 정리는 그날 요약들의 챙길 안내 줄을 모은다`() {
        val b = Briefing(time = 2L, fromTime = 1L, label = "요약", count = 1, text = "🙋 답할 것\n- 무엇\n\n" + Notice.section(listOf(n("02-000-0000", training))))
        val l = Notice.lines(listOf(b, b))
        assertEquals(1, l.size)
        assertTrue(l[0], l[0].contains("대상자 확정 안내"))
    }
}
