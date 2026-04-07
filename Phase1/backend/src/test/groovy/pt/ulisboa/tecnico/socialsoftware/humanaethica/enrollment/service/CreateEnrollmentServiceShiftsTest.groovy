package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.service

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.ShiftRepository
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

@DataJpaTest
class CreateEnrollmentServiceShiftsTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    public static final String EMPTY = 'empty'

    @Autowired
    ShiftRepository shiftRepository

    def volunteer
    def activity
    def shift1
    def shift2

    def setup() {
        def institution = institutionService.getDemoInstitution()
        volunteer = authUserService.loginDemoVolunteerAuth().getUser()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,
            ACTIVITY_DESCRIPTION_1,IN_ONE_DAY,IN_TWO_DAYS,IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def shiftDto1 = new ShiftDto()
        shiftDto1.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto1.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(2))
        shiftDto1.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto1.location = SHIFT_LOCATION_1
        shift1 = createShift(activity, shiftDto1)

        def shiftDto2 = new ShiftDto()
        shiftDto2.startTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(3))
        shiftDto2.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(5))
        shiftDto2.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto2.location = SHIFT_LOCATION_2
        shift2 = createShift(activity, shiftDto2)
    }

    def 'create enrollment'() {
        given:
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.shiftIds = [shift1.id, shift2.id]

        when:
        def result = enrollmentService.createEnrollment(volunteer.id, enrollmentDto)

        then:
        result.motivation == ENROLLMENT_MOTIVATION_1
        result.shiftIds.size() == 2
        result.shiftIds.contains(shift1.id)
        result.shiftIds.contains(shift2.id)

        and:
        enrollmentRepository.findAll().size() == 1
        def storedEnrollment = enrollmentRepository.findAll().get(0)
        storedEnrollment.motivation == ENROLLMENT_MOTIVATION_1
        storedEnrollment.activity.id == activity.id
        storedEnrollment.volunteer.id == volunteer.id
        storedEnrollment.shifts.size() == 2
        storedEnrollment.shifts*.id.contains(shift1.id)
        storedEnrollment.shifts*.id.contains(shift2.id)
    }

    @Unroll
    def 'invalid arguments: volunteerId=#volunteerId | shifts=#shiftsValue'() {
        given:
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.shiftIds = getShiftIds(shiftsValue)

        when:
        enrollmentService.createEnrollment(getVolunteerId(volunteerId), getEnrollmentDto(enrollmentValue, enrollmentDto))

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        and:
        enrollmentRepository.findAll().size() == 0

        where:
        volunteerId | shiftsValue | enrollmentValue || errorMessage
        null        | EXIST       | EXIST           || ErrorMessage.USER_NOT_FOUND
        NO_EXIST    | EXIST       | EXIST           || ErrorMessage.USER_NOT_FOUND
        EXIST       | null        | EXIST           || ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS
        EXIST       | EMPTY       | EXIST           || ErrorMessage.ENROLLMENT_REQUIRES_SHIFTS
        EXIST       | NO_EXIST    | EXIST           || ErrorMessage.SHIFT_NOT_FOUND
        EXIST       | EXIST       | null            || ErrorMessage.ENROLLMENT_REQUIRES_MOTIVATION
    }

    def getVolunteerId(volunteerId) {
        if (volunteerId == EXIST)
            return volunteer.id
        else if (volunteerId == NO_EXIST)
            return 222
        else
            return null
    }

    def getEnrollmentDto(value, enrollmentDto) {
        if (value == EXIST) {
            return enrollmentDto
        }
        return null
    }

    def getShiftIds(value) {
        if (value == EXIST)
            return [shift1.id, shift2.id]
        else if (value == NO_EXIST)
            return [9999]
        else if (value == EMPTY)
            return []
        else
            return null
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}