package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import spock.lang.Unroll
import java.time.LocalDateTime

@DataJpaTest
class CreateShiftMethodTest extends SpockTest {
    Activity activity = Mock()
    Shift otherShift = Mock()
    def shiftDto

    def setup() {
        given: "shift info"
        shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto.location = SHIFT_LOCATION_1   
    }

    def "create shift"() {
        given:
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS   
        activity.getParticipantsNumberLimit() >> 5

        when:
        def result = new Shift(activity, shiftDto)

        then: "check results"
        result.activity == activity
        result.startTime == IN_ONE_DAY
        result.endTime == IN_TWO_DAYS
        result.participantsLimit == PARTICIPANTS_LIMIT_1
        result.location == SHIFT_LOCATION_1
    }

    @Unroll
    def "create shift with startTime >= endTime"() {
        given:
        shiftDto.startTime = DateHandler.toISOString(startTime)
        shiftDto.endTime = DateHandler.toISOString(endTime)
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS  
        activity.getParticipantsNumberLimit() >> 5 

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.errorMessage == errorMessage

        where:
        startTime   | endTime    || errorMessage       
        IN_ONE_DAY  | IN_ONE_DAY || ErrorMessage.SHIFT_START_AFTER_END
        IN_TWO_DAYS | IN_ONE_DAY || ErrorMessage.SHIFT_START_AFTER_END
    }


    @Unroll
    def "create shift and violate invariants participantsLimit and location are required: participantsLimit=#participantsLimit | location=#location"() {
        given:
        shiftDto.setParticipantsLimit(participantsLimit)
        shiftDto.setLocation(location)
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS   
        activity.getParticipantsNumberLimit() >> 5

        when: 
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        participantsLimit    | location         || errorMessage
        null                 | SHIFT_LOCATION_1 || ErrorMessage.SHIFT_REQUIRES_PARTICIPANTS_LIMIT
        PARTICIPANTS_LIMIT_1 | null             || ErrorMessage.SHIFT_REQUIRES_LOCATION
        PARTICIPANTS_LIMIT_1 | " "              || ErrorMessage.SHIFT_REQUIRES_LOCATION
    }

    @Unroll
    def "create shift and violate dates are required invariant: startTime=#startTime | endTime=#endTime"() {
        given:
        shiftDto.setStartTime(startTime instanceof LocalDateTime ? DateHandler.toISOString(startTime) : startTime as String)
        shiftDto.setEndTime(endTime instanceof LocalDateTime ? DateHandler.toISOString(endTime) : endTime as String)
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS  
        activity.getParticipantsNumberLimit() >> 5 

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        where:
        startTime              | endTime                 || errorMessage
        null                   | IN_TWO_DAYS             || ErrorMessage.SHIFT_INVALID_DATE
        "  "                   | IN_TWO_DAYS             || ErrorMessage.SHIFT_INVALID_DATE
        "2024-01-12 12:00:00"  | IN_TWO_DAYS             || ErrorMessage.SHIFT_INVALID_DATE
        IN_ONE_DAY             | null                    || ErrorMessage.SHIFT_INVALID_DATE
        IN_ONE_DAY             | "   "                   || ErrorMessage.SHIFT_INVALID_DATE
        IN_ONE_DAY             | "2024-01-12 12:00:00"   || ErrorMessage.SHIFT_INVALID_DATE
    }

    @Unroll
    def "create shift and violate location size invariant: location=#location"() {
        given:
        shiftDto.location = location
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS 
        activity.getParticipantsNumberLimit() >> 5

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_LOCATION_INVALID

        where:
        location << [
            "a" * 19,
            "a" * 201
        ]
    }

    @Unroll
    def "create shift and violate activity period invariant: startTime=#startTime | endTime=#endTime"() {
        given:
        shiftDto.setStartTime(DateHandler.toISOString(startTime))
        shiftDto.setEndTime(DateHandler.toISOString(endTime))
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS   
        activity.getParticipantsNumberLimit() >> 5

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == errorMessage

        // Activity -> IN_ONE_DAY - IN_TWO_DAYS
        where:
        startTime   | endTime      || errorMessage
        NOW         | IN_TWO_DAYS  || ErrorMessage.SHIFT_OUTSIDE_ACTIVITY_PERIOD
        IN_ONE_DAY  | IN_THREE_DAYS || ErrorMessage.SHIFT_OUTSIDE_ACTIVITY_PERIOD
    }

    @Unroll
    def "create shift and violate participants limit positive invariant: participantsLimit=#participantsLimit"() {
        given:
        shiftDto.setParticipantsLimit(participantsLimit)
        activity.getState() >> Activity.State.APPROVED
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 5

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_PARTICIPANTS_LIMIT_INVALID

        where:
        participantsLimit << [0, -1]
    }

    @Unroll
    def "create shift and violate activity approved invariant: state=#state"() {
        given:
        activity.getState() >> state
        activity.getStartingDate() >> IN_ONE_DAY
        activity.getEndingDate() >> IN_TWO_DAYS
        activity.getParticipantsNumberLimit() >> 5

        when:
        new Shift(activity, shiftDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.SHIFT_ACTIVITY_NOT_APPROVED

        where:
        state << [Activity.State.REPORTED, Activity.State.SUSPENDED]
    }

    def "create shift and violate activity participants limit invariant"() {
    given:
    activity.getState() >> Activity.State.APPROVED
    activity.getStartingDate() >> IN_ONE_DAY
    activity.getEndingDate() >> IN_TWO_DAYS
    activity.getAlreadyBookedNum() >> 6
    activity.getParticipantsNumberLimit() >> 5

    when:
    new Shift(activity, shiftDto)

    then:
    def error = thrown(HEException)
    error.getErrorMessage() == ErrorMessage.SHIFT_EXCEEDS_ACTIVITY_PARTICIPANTS_LIMIT
}

@TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}

}