package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.webservice

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.WebClient
import org.springframework.web.reactive.function.client.WebClientResponseException
import pt.ulisboa.tecnico.socialsoftware.humanaethica.SpockTest
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity
import pt.ulisboa.tecnico.socialsoftware.humanaethica.auth.domain.AuthUser
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreateParticipationWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def participationDtoMember
    def participationDtoVolunteer
    def shift
    def enrollment


    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        // Create activityDto and activity
        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                NOW.plusDays(1), NOW.plusDays(2), NOW.plusDays(3), null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def volunteer = authUserService.loginDemoVolunteerAuth().getUser()

        // Create shift with that activity
        def shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(NOW.plusDays(2))
        shiftDto.endTime = DateHandler.toISOString(NOW.plusDays(3))
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto.location = SHIFT_LOCATION_1
        shift = createShift(activity, shiftDto)

        // Create enrollment with that shift
        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.volunteerId = volunteer.getId()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.shiftIds = [shift.id]

        enrollment = enrollmentService.createEnrollment(volunteer.id, enrollmentDto)

        // Move time forward (forwarded 6 days)
        activity.setApplicationDeadline(NOW.minusDays(5))
        activity.setStartingDate(NOW.minusDays(4))
        activity.setEndingDate(NOW.minusDays(3))
        activityRepository.save(activity)
        shift.startTime = NOW.minusDays(4)              // Shift time is directly in LocalDateTime
        shift.endTime = NOW.minusDays(3)
        shiftRepository.save(shift)

        // Create participation members and volunteers
        participationDtoMember = new ParticipationDto()
        participationDtoMember.memberRating = 5
        participationDtoMember.memberReview = MEMBER_REVIEW
        participationDtoMember.volunteerId = volunteer.id

        participationDtoVolunteer = new ParticipationDto()
        participationDtoVolunteer.volunteerRating = 5
        participationDtoVolunteer.volunteerReview = VOLUNTEER_REVIEW
        participationDtoVolunteer.volunteerId = volunteer.id
    }

    def 'member create participation'() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/shifts/' + shift.id + '/enrollments/' + enrollment.id + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        response.memberRating == 5
        response.memberReview == MEMBER_REVIEW
        and:
        participationRepository.getParticipationsByActivityId(activity.id).size() == 1
        def storedParticipant = participationRepository.getParticipationsByActivityId(activity.id).get(0)
        storedParticipant.memberRating == 5
        storedParticipant.memberReview == MEMBER_REVIEW


        cleanup:
        deleteAll()
    }

    def 'member create participation with error'() {
        given:
        demoMemberLogin()
        and:
        participationDtoMember.memberRating = 10

        when:
        def response = webClient.post()
                .uri('/shifts/' + shift.id + '/enrollments/' + enrollment.id + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        participationRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def 'admin cannot create participation'() {
        given:
        demoAdminLogin()

        when:
        def response = webClient.post()
                .uri('/shifts/' + shift.id + '/enrollments/' + enrollment.id + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        participationRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def 'volunteer cannot create participation'() {
        given:
        demoVolunteerLogin()

        when:
        def response = webClient.post()
                .uri('/shifts/' + shift.id + '/enrollments/' + enrollment.id + '/participations')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(participationDtoMember)
                .retrieve()
                .bodyToMono(ParticipationDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        participationRepository.count() == 0

        cleanup:
        deleteAll()
    }
}
