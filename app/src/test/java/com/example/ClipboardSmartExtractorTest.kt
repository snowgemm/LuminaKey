package com.example

import com.example.data.ClipboardSmartChipType
import com.example.data.ClipboardSmartExtractor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardSmartExtractorTest {

    @Test
    fun detectsAndRejectsRawContentUriPollution() {
        assertTrue(ClipboardSmartExtractor.isRawContentUriPollution("content://media/external/images/media/12345"))
        assertTrue(ClipboardSmartExtractor.isRawContentUriPollution("file:///storage/emulated/0/DCIM/photo.jpg"))
        assertFalse(ClipboardSmartExtractor.isRawContentUriPollution("Xem ảnh tại https://example.com/photo.jpg"))
        assertFalse(ClipboardSmartExtractor.isRawContentUriPollution("Mã OTP của bạn là 482910"))
    }

    @Test
    fun extractsOtpUrlEmailAndPhonePayloadsCleanly() {
        val sms = "Ma xac thuc OTP cua ban la 849201. Chi tiet tai https://luminakey.app/verify hoac support@luminakey.app, hotline 0912.345.678."
        val chips = ClipboardSmartExtractor.extractSmartChips(sms)

        val otpChip = chips.firstOrNull { it.type == ClipboardSmartChipType.OTP }
        assertEquals("849201", otpChip?.pastePayload)

        val urlChip = chips.firstOrNull { it.type == ClipboardSmartChipType.URL }
        assertEquals("https://luminakey.app/verify", urlChip?.pastePayload)

        val emailChip = chips.firstOrNull { it.type == ClipboardSmartChipType.EMAIL }
        assertEquals("support@luminakey.app", emailChip?.pastePayload)

        val phoneChip = chips.firstOrNull { it.type == ClipboardSmartChipType.PHONE }
        assertEquals("0912345678", phoneChip?.pastePayload)
    }

    @Test
    fun freshBarChipPreservesFullTextWhileSmartChipsExtractExactOtp() {
        val sms = "VCB: Ma OTP giao dich cua Quy khach la 654321. Hieu luc trong 2 phut."
        val (label, payload) = ClipboardSmartExtractor.buildFreshBarChip(sms)
        assertTrue(label.startsWith("VCB: Ma OTP"))
        assertEquals(sms, payload)

        val otpChip = ClipboardSmartExtractor.extractSmartChips(sms)
            .firstOrNull { it.type == ClipboardSmartChipType.OTP }
        assertEquals("OTP: 654321", otpChip?.chipLabel)
        assertEquals("654321", otpChip?.pastePayload)
    }
}
