package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@DataJpaTest
class GetEnrollmentsByActivityServiceShiftsTest extends SpockTest {
    def activity
    def otherActivity
    def shift
    def shift2
    def otherShift

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(
                ACTIVITY_NAME_1,
                ACTIVITY_REGION_1,
                5,
                ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY,
                IN_TWO_DAYS,
                IN_THREE_DAYS,
                null
        )

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        def shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(1))
        shiftDto.participantsLimit = 1
        shiftDto.location = SHIFT_LOCATION_1
        shift = createShift(activity, shiftDto)

        def shiftDto2 = new ShiftDto()
        shiftDto2.startTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(2))
        shiftDto2.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(3))
        shiftDto2.participantsLimit = 1
        shiftDto2.location = SHIFT_LOCATION_2
        shift2 = createShift(activity, shiftDto2)

        def otherShiftDto = new ShiftDto()
        otherShiftDto.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        otherShiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(1))
        otherShiftDto.participantsLimit = 1
        otherShiftDto.location = SHIFT_LOCATION_3
        otherShift = createShift(otherActivity, otherShiftDto)
    }

    def "get two enrollments of the same activity"() {
        given:
        def volunteerOne = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)
        def volunteerTwo = createVolunteer(USER_2_NAME, USER_2_USERNAME, USER_2_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)

        and:
        createEnrollmentShifts(volunteerOne, [shift], ENROLLMENT_MOTIVATION_1)
        createEnrollmentShifts(volunteerTwo, [shift2], ENROLLMENT_MOTIVATION_2)

        when:
        def enrollments = enrollmentService.getEnrollmentsByActivity(activity.id)

        then:
        enrollments.size() == 2
        enrollments.get(0).motivation == ENROLLMENT_MOTIVATION_1
        enrollments.get(1).motivation == ENROLLMENT_MOTIVATION_2
    }

    def "get one enrollment of an activity"() {
        given:
        def volunteer = createVolunteer(USER_1_NAME, USER_1_USERNAME, USER_1_EMAIL, AuthUser.Type.NORMAL, User.State.APPROVED)

        and:
        createEnrollmentShifts(volunteer, [shift], ENROLLMENT_MOTIVATION_1)
        createEnrollmentShifts(volunteer, [otherShift], ENROLLMENT_MOTIVATION_2)

        when:
        def enrollments = enrollmentService.getEnrollmentsByActivity(activity.id)

        then:
        enrollments.size() == 1
        enrollments.get(0).motivation == ENROLLMENT_MOTIVATION_1
    }

    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        enrollmentService.getEnrollmentsByActivity(activityId)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        activityId || errorMessage
        null       || ErrorMessage.ACTIVITY_NOT_FOUND
        222        || ErrorMessage.ACTIVITY_NOT_FOUND
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}