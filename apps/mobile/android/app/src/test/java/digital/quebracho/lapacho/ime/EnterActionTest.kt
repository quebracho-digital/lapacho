package digital.quebracho.lapacho.ime

import android.text.InputType.TYPE_CLASS_NUMBER
import android.text.InputType.TYPE_CLASS_TEXT
import android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
import android.text.InputType.TYPE_TEXT_FLAG_IME_MULTI_LINE
import android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
import android.view.inputmethod.EditorInfo.IME_ACTION_DONE
import android.view.inputmethod.EditorInfo.IME_ACTION_GO
import android.view.inputmethod.EditorInfo.IME_ACTION_NEXT
import android.view.inputmethod.EditorInfo.IME_ACTION_NONE
import android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH
import android.view.inputmethod.EditorInfo.IME_ACTION_SEND
import android.view.inputmethod.EditorInfo.IME_ACTION_UNSPECIFIED
import android.view.inputmethod.EditorInfo.IME_FLAG_NO_ENTER_ACTION
import android.view.inputmethod.EditorInfo.IME_FLAG_NO_EXTRACT_UI
import digital.quebracho.lapacho.ime.LapachoIme.Companion.enterAction
import digital.quebracho.lapacho.ime.LapachoIme.Companion.enterLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnterActionTest {
    @Test fun aSearchFieldSearches() {
        assertEquals(IME_ACTION_SEARCH, enterAction(TYPE_CLASS_TEXT, IME_ACTION_SEARCH or IME_FLAG_NO_EXTRACT_UI))
    }

    @Test fun everyActionAFieldCanAskForIsFollowedAndShown() {
        val actions = listOf(IME_ACTION_SEARCH, IME_ACTION_GO, IME_ACTION_SEND, IME_ACTION_NEXT, IME_ACTION_DONE)
        for (a in actions) assertEquals(a, enterAction(TYPE_CLASS_TEXT, a))
        assertEquals(IME_ACTION_DONE, enterAction(TYPE_CLASS_NUMBER or TYPE_NUMBER_VARIATION_PASSWORD, IME_ACTION_DONE))
        // Each has its own label, none of them the line break's.
        assertEquals(actions.size + 1, (actions.map { enterLabel(it) } + enterLabel(null)).toSet().size)
    }

    @Test fun otherwiseItIsALineBreak() {
        assertNull(enterAction(TYPE_CLASS_TEXT, IME_ACTION_UNSPECIFIED))
        assertNull(enterAction(TYPE_CLASS_TEXT, IME_ACTION_NONE))
        assertNull(enterAction(TYPE_CLASS_TEXT, IME_ACTION_SEND or IME_FLAG_NO_ENTER_ACTION))
        assertNull(enterAction(TYPE_CLASS_TEXT or TYPE_TEXT_FLAG_MULTI_LINE, IME_ACTION_SEND))
        assertNull(enterAction(TYPE_CLASS_TEXT or TYPE_TEXT_FLAG_IME_MULTI_LINE, IME_ACTION_DONE))
    }
}
