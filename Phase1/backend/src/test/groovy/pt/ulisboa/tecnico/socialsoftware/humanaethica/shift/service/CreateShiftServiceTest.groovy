package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.service

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import spock.lang.Unroll

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto

@DataJpaTest
class CreateShiftServiceTest extends SpockTest {
    public static final String EXIST = 'exist'
    public static final String NO_EXIST = 'noExist'
    def activity
    def shiftDto

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                THREE_DAYS_AGO, TWO_DAYS_AGO, IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

    }

    def 'create shift' () {
        given:
        def shiftDto = new ShiftDto()
        shiftDto.id = 1
        shiftDto.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto.location = SHIFT_LOCATION_1
        shiftDto.activityId = activity.id

        when:
        // create a shift
        def result = shiftService.createShift(activity.id, shiftDto)

        then:
        // check result attributes (type shiftDto)
        result.id == 1
        result.startTime == DateHandler.toISOString(IN_ONE_DAY)
        result.endTime == DateHandler.toISOString(IN_TWO_DAYS)
        result.participantsLimit == PARTICIPANTS_LIMIT_1
        result.location == SHIFT_LOCATION_1
        result.activityId == activity.id

        and:
        shiftRepository.findAll().size() == 1
        // and check the stored shift's attributes (type shift)
        def storedShift = shiftRepository.findAll().get(0)
        storedShift.id == 1
        storedShift.startTime == IN_ONE_DAY        // shiftDto stores in ISO8601 but shift stores in LocalDateTime directly
        storedShift.endTime == IN_TWO_DAYS
        storedShift.participantsLimit == PARTICIPANTS_LIMIT_1
        storedShift.location == SHIFT_LOCATION_1
        storedShift.activity.getId() == activity.id

    }

    @Unroll
    def 'invalid arguments: activityId=#activityId'() {
        given:
        def shiftDto = new ShiftDto()
        shiftDto.id == 1
        shiftDto.startTime == DateHandler.toISOString(IN_ONE_DAY)
        shiftDto.endTime == DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto.location = SHIFT_LOCATION_1


        when:
        shiftService.createShift(getActivityId(activityId), getShiftDto(shiftValue, shiftDto))

        // Verify that one of these errors is thrown 
        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage
        and:
        shiftRepository.findAll().size() == 0

        where:
        activityId | shiftValue      || errorMessage
        null       | EXIST           || ErrorMessage.ACTIVITY_NOT_FOUND
        NO_EXIST   | EXIST           || ErrorMessage.ACTIVITY_NOT_FOUND
        EXIST      | null            || ErrorMessage.SHIFT_REQUIRES_INFORMATION

    }


    // Running this function is basically seeing if the activityId exists or not
    def getActivityId(activityId) {
        if (activityId == EXIST)
            return activity.id
        else if (activityId == NO_EXIST)
            return 222
        else
            return null
    }

    def getShiftDto(value, shiftDto) {
        if (value == EXIST) {
            return shiftDto
        }
        return null
    }


    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}
