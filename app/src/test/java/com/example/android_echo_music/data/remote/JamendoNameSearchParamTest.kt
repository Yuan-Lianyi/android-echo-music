package com.example.android_echo_music.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/** `namesearch` 参数构造：单字节查询补通配符，其余原样。 */
class JamendoNameSearchParamTest {

    @Test
    fun `single ascii char gets wildcard suffix`() {
        assertEquals("a*", nameSearchParam("a"))
        assertEquals("1*", nameSearchParam("1"))
    }

    @Test
    fun `multi char or chinese query stays unchanged`() {
        assertEquals("ab", nameSearchParam("ab"))
        assertEquals("周", nameSearchParam("周"))
    }
}
