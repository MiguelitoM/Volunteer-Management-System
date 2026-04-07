package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import spock.lang.Unroll

import java.time.LocalDateTime

@DataJpaTest
class CreateEnrollmentWithMethodShiftsTest extends SpockTest {
    Activity activity = Mock()
    Volunteer volunteer = Mock()
    Volunteer otherVolunteer = Mock()
    Enrollment otherEnrollment = Mock()
    Shift shift1 = Mock()
    Shift shift2 = Mock()
    def enrollmentDto

    def setup() {
        enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        volunteer.getId() >> 1
        otherVolunteer.getId() >> 2
    }

    def "create enrollment with shifts"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1, shift2]
        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []
        otherEnrollment.getVolunteer() >> otherVolunteer
        shift1.getActivity() >> activity
        shift2.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        when:
        def result = new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then: "check results"
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.enrollmentDateTime.isBefore(LocalDateTime.now())
        result.activity == activity
        result.volunteer == volunteer
        result.shifts.size() == 2
        result.shifts.contains(shift1)
        result.shifts.contains(shift2)

        and: "check that it is added"
        1 * volunteer.addEnrollment(_)
    }

    @Unroll
    def "create enrollment with shifts and violate motivation is required invariant: motivation=#motivation"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1, shift2]
        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []
        otherEnrollment.getVolunteer() >> otherVolunteer
        enrollmentDto.motivation = motivation
        shift1.getActivity() >> activity
        shift2.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        when:
        new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        motivation || errorMessage
        null       || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "   "      || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
        "< 10"     || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
    }

    def "create enrollment with shifts and violate enrollment before deadline invariant"() {
        given:
        activity.getApplicationDeadline() >> ONE_DAY_AGO
        activity.getShifts() >> [shift1, shift2]
        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []
        otherEnrollment.getVolunteer() >> otherVolunteer
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        shift1.getActivity() >> activity
        shift2.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        when:
        new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_AFTER_DEADLINE
    }

    def "create enrollment with shifts and violate enroll once invariant"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1, shift2]
        shift1.getEnrollments() >> [otherEnrollment]
        shift2.getEnrollments() >> []
        otherEnrollment.getVolunteer() >> volunteer
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        shift1.getActivity() >> activity
        shift2.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)
        when:
        new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_VOLUNTEER_IS_ALREADY_ENROLLED
    }

    @Unroll
    def "create enrollment and violate shifts required invariant: shifts=#shifts"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1, shift2]
        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []
        otherEnrollment.getVolunteer() >> otherVolunteer
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        shift1.getActivity() >> activity
        shift2.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        when:
        new Enrollment(volunteer, shifts, enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS

        where:
        shifts << [null, []]
    }

    def "create enrollment with shifts from different activities"() {
        given:
        def otherActivity = Mock(Activity)
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1]
        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []
        otherActivity.getApplicationDeadline() >> IN_ONE_DAY
        otherActivity.getShifts() >> [shift2]
        otherEnrollment.getVolunteer() >> otherVolunteer

        shift1.getActivity() >> activity
        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getActivity() >> otherActivity
        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        when:
        new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_MUST_BELONG_TO_SAME_ACTIVITY
    }

    def "create enrollment with overlapping shifts"() {
        given:
        activity.getApplicationDeadline() >> IN_ONE_DAY
        activity.getShifts() >> [shift1, shift2]
        otherEnrollment.getVolunteer() >> otherVolunteer

        shift1.getActivity() >> activity
        shift2.getActivity() >> activity

        shift1.getEnrollments() >> []
        shift2.getEnrollments() >> []

        shift1.getStartTime() >> IN_TWO_DAYS
        shift1.getEndTime() >> IN_TWO_DAYS.plusHours(2)

        shift2.getStartTime() >> IN_TWO_DAYS.plusHours(1)
        shift2.getEndTime() >> IN_TWO_DAYS.plusHours(3)

        when:
        new Enrollment(volunteer, [shift1, shift2], enrollmentDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.ENROLLMENT_SHIFTS_CANNOT_OVERLAP
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}