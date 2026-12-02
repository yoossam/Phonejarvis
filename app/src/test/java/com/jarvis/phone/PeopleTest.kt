package com.jarvis.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 2026-12-02 선생님 캡처: '권지혜 선생님' 줄에 '김현수선생님'이 한 말이 섞임 — 호칭('선생님')이 혼자 이름으로 들어가 있었음 */
class PeopleTest {
    private val group = PeopleGroup("g1", "🤝", "지인", "custom")
    private fun noti(title: String, text: String) = NotiItem(0, "com.kakao.talk", "카카오톡", title, text, 0L, "")

    @Test fun 호칭은_혼자_이름이_되지_않고_앞_이름에_붙음() {
        assertEquals(listOf("권지혜 선생님"), People.splitNames("권지혜 선생님"))
        assertEquals(listOf("김교감", "박부장", "이선생"), People.splitNames("김교감, 박부장 이선생"))
        assertEquals(listOf("민수쌤", "최주무관"), People.splitNames("민수 쌤\n최주무관"))   // 한 글자 조각은 예전 규칙대로 붙여 한 이름
    }

    @Test fun 예전에_들어간_호칭만으로는_사람을_알아보지_않음() {
        val book = listOf(group to listOf("권지혜", "선생님"))
        assertNull(People.find(book, noti("김현수선생님", "형 너무 좋죠"), bodyToo = false))
        assertEquals("권지혜", People.find(book, noti("권지혜 선생님", "오키요~~!!"), bodyToo = false)?.second)
    }

    @Test fun 안_보이는_글자가_낀_이름도_같은_사람으로() {
        val book = listOf(group to listOf("권지혜", "김현수선생님", "선생님", "선생님\u200B"))
        assertEquals("김현수선생님", People.find(book, noti("김현수\u200B선생님", "형 너무 좋죠"), bodyToo = false)?.second)
        assertEquals("권지혜", People.find(book, noti("권\u2068지혜\u2069 선생님", "오키요~~!!"), bodyToo = false)?.second)
        assertNull(People.find(book, noti("박민수\u200B선생님", "네"), bodyToo = false))
    }

    @Test fun 이미_넣은_사람은_추천에_다시_안_뜸() {
        val recent = listOf("카카오톡", "권지혜 선생님", "권지혜\u200B 선생님", "김현수선생님", "박민수 선생님", "박민수  선생님")
        assertEquals(listOf("카카오톡", "박민수 선생님"), People.notYetMembers(recent, listOf("권지혜", "김현수선생님", "선생님")))
    }

    @Test fun 띄어_쓴_이름도_붙여_쓴_알림과_맞음() {
        val book = listOf(group to listOf("권지혜 선생님"))
        assertEquals("권지혜 선생님", People.find(book, noti("권지혜선생님", "네"), bodyToo = false)?.second)
    }
}
