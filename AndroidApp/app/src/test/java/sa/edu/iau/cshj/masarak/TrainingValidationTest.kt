package sa.edu.iau.cshj.masarak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import sa.edu.iau.cshj.masarak.ui.viewmodel.TrainingLogic

class TrainingValidationTest {
    @Test
    fun attendanceRejectsNonFiniteHoursAndRetainsDecimalInput() {
        assertEquals(R.string.training_hours_invalid, TrainingLogic.validateWeek("3", "NaN").error)
        val input = TrainingLogic.validateWeek("3", "18,5")
        assertNull(input.error)
        assertEquals(3, input.days)
        assertEquals(1110, input.minutes)
    }

    @Test
    fun evaluationRejectsNonFiniteAndQuarterPointGrades() {
        assertEquals(R.string.evaluation_grade_missing, TrainingLogic.validateGrade("NaN", "").error)
        assertEquals(R.string.evaluation_grade_step, TrainingLogic.validateGrade("8.25", "").error)
        val input = TrainingLogic.validateGrade("8.5", " Good progress ")
        assertNull(input.error)
        assertEquals(8.5f, input.grade, 0f)
        assertEquals("Good progress", input.comment)
    }
}
