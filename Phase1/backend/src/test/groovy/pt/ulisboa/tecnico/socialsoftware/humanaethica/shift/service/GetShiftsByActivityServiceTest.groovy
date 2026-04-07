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

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.ShiftService
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto

@DataJpaTest
class GetShiftsByActivityServiceTest extends SpockTest {
    def activity
    def otherActivity
    def shiftDto1
    def shiftDto2

    def setup() {
        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                ONE_DAY_AGO, NOW, IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activityDto.name = ACTIVITY_NAME_2
        otherActivity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(otherActivity)

        // create 2 shiftDto with different information for each (1 attribute is enough)
        // (not the IDs because IDs for classes are automatically created by the Java Persistence API)
        shiftDto1 = new ShiftDto()
        shiftDto1.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto1.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto1.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto1.location = SHIFT_LOCATION_1

        shiftDto2 = new ShiftDto()
        shiftDto2.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto2.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto2.participantsLimit = PARTICIPANTS_LIMIT_3
        shiftDto2.location = SHIFT_LOCATION_2
        

    }

    // Create 2 shifts for the same activity, get the list of shifts and verify that the list is those two shifts 
    def "get two shifts of the same activity"() {
        given:
        createShift(activity, shiftDto1)
        createShift(activity, shiftDto2)

        when:
        // Pulls a ShiftDto list from the database
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 2
        // Checking the location attribute is enough to differentiate them
        shifts.get(0).location == SHIFT_LOCATION_1
        shifts.get(0).activityId == activity.id

        shifts.get(1).location == SHIFT_LOCATION_2
        shifts.get(1).activityId == activity.id
    }

    // Create 2 shifts for two different activities, get the list and verify that only one of them is in the list
    def "get one shift of an activity"() {
        given:
        createShift(activity, shiftDto1)
        createShift(otherActivity, shiftDto2)

        when:
        def shifts = shiftService.getShiftsByActivity(activity.id)

        then:
        shifts.size() == 1
        shifts.get(0).location == SHIFT_LOCATION_1
        shifts.get(0).activityId == activity.id
    }

    // Verify that the activity not found error is thrown
    def "activity does not exist or is null: activityId=#activityId"() {
        when:
        shiftService.getShiftsByActivity(activityId)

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
