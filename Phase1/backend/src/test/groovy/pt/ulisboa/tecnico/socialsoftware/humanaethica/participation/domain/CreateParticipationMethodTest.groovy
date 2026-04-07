package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain

import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.boot.test.context.TestConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.BeanConfiguration
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.Volunteer
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import spock.lang.Unroll

import java.time.LocalDateTime


@DataJpaTest
class CreateParticipationMethodTest extends SpockTest {
    Activity activity = Mock()
    Shift shift = Mock()
    Volunteer volunteer = Mock()
    Enrollment enrollment = Mock()
    Volunteer otherVolunteer = Mock()
    Participation otherParticipation = Mock()
    def participationDto

    def setup() {
        given:
        participationDto = new ParticipationDto()
    }

    def "create participation with shift"() {
        given:
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW

        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        def result = new Participation(enrollment, shift, participationDto)

        then: "checks results"
        result.memberRating == 5
        result.memberReview ==  MEMBER_REVIEW
        result.acceptanceDate.isBefore(LocalDateTime.now())
        result.shift == shift
        // We just need to check an attribute to check the attributes were also stored over okay
        result.shift.getLocation() == SHIFT_LOCATION_1
        result.enrollment == enrollment
        result.enrollment.getMotivation() == ENROLLMENT_MOTIVATION_1

        and: "check that it is added"
        1 * shift.addParticipation(_)
        // we dont check for an invocation of enrollment.setParticipation because this function can only be called in the service layer, due to Transient nature of participation
    }

    def "create participation with shift and violate participate once invariant"() {
        given:
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW
        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO
        
        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        // Substitute for enrollment when the relationship between volunteer and participation is removed ??
        otherParticipation.getVolunteer() >> volunteer          // The change that violates invariant

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_VOLUNTEER_IS_ALREADY_PARTICIPATING
    }

    def "create participation with shift and violate acceptance after deadline invariant"() {
        given:
        participationDto.memberRating = 5
        participationDto.memberReview = MEMBER_REVIEW

        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> IN_ONE_DAY          // The change that violates invariant

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = null

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ACCEPTANCE_BEFORE_DEADLINE
    }

    def "create participation with shift and violate rating before end invariant"() {
        given:
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.memberRating = 5

        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> IN_THREE_DAYS                         // The change that violates invariant
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BEFORE_END
    }

    
    def "create participant and violate number of participants less or equal limit invariant"() {
        given:
        participationDto.memberReview = MEMBER_REVIEW
        participationDto.memberRating = 5

        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO                         
        shift.getParticipantsLimit() >> 1                               // The change that violates invariant
        shift.getNumberOfParticipatingVolunteers() >> 2                 // The change that violates invariant
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getNumberOfParticipatingVolunteers() >> 2
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_IS_FULL
    }
    

    @Unroll
    def "create participation with shift and violate member rating in range 1..5: rating=#rating"() {
        given:
        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO 
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberRating = rating

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer rating in range 1..5: rating=#rating"() {
        given:
        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO 
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerRating = rating

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_RATING_BETWEEN_ONE_AND_FIVE

        where:
        rating << [-5,0,6,20]
    }

    @Unroll
    def "create participation and violate volunteer review length: review=#review"() {
        given:
        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO 
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.volunteerReview = review

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }

    @Unroll
    def "create participation and violate member review length: review=#review"() {
        given:
        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO 
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [shift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer
        and:
        participationDto.memberReview = review

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_REVIEW_LENGTH_INVALID

        where:
        review << ["", "123456789","a".repeat(MAX_REVIEW_LENGTH + 1)]
    }

    def "create participation with shift and violate enrollment must have shift invariant"() {
        given:
        Shift otherShift = Mock()

        shift.getParticipations() >> [otherParticipation]
        shift.getStartTime() >> TWO_DAYS_AGO
        shift.getEndTime() >> ONE_DAY_AGO
        shift.getParticipantsLimit() >> 4
        shift.getNumberOfParticipatingVolunteers() >> 1
        shift.getLocation() >> SHIFT_LOCATION_1
        shift.getActivity() >> activity
        shift.getActivity().getApplicationDeadline() >> TWO_DAYS_AGO

        otherShift.getActivity() >> activity

        enrollment.getMotivation() >> ENROLLMENT_MOTIVATION_1
        enrollment.getEnrollmentDateTime() >> THREE_DAYS_AGO
        enrollment.getShifts() >> [otherShift]
        enrollment.getVolunteer() >> volunteer

        otherParticipation.getVolunteer() >> otherVolunteer

        when:
        new Participation(enrollment, shift, participationDto)

        then:
        def error = thrown(HEException)
        error.getErrorMessage() == ErrorMessage.PARTICIPATION_ENROLLMENT_DOES_NOT_HAVE_SHIFT
    }

    @TestConfiguration
    static class LocalBeanConfiguration extends BeanConfiguration {}
}