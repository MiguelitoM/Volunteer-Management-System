package pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.webservice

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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class DeleteEnrollmentWebServiceShiftsIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def volunteer
    def shift
    def enrollmentId

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()
        volunteer = authUserService.loginDemoVolunteerAuth().getUser()

        def activityDto = createActivityDto(
                ACTIVITY_NAME_1,
                ACTIVITY_REGION_1,
                2,
                ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY,
                IN_TWO_DAYS,
                IN_THREE_DAYS,
                null
        )

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def shiftDto = new ShiftDto()
        shiftDto.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(1))
        shiftDto.participantsLimit = 1
        shiftDto.location = SHIFT_LOCATION_1
        shift = new Shift(activity, shiftDto)
        shiftRepository.save(shift)

        def enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.volunteerId = volunteer.id
        enrollmentDto.shiftIds = [shift.id]

        enrollmentService.createEnrollment(volunteer.id, enrollmentDto)

        def storedEnrollment = enrollmentRepository.findAll().get(0)
        enrollmentId = storedEnrollment.id
    }

    def 'login as a volunteer and remove an enrollment with shifts'() {
        given: 'a volunteer'
        demoVolunteerLogin()

        when: 'the volunteer deletes the enrollment'
        def response = webClient.delete()
                .uri("/enrollments/" + enrollmentId)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then: "check response"
        response.motivation == ENROLLMENT_MOTIVATION_1

        and: "check database"
        enrollmentRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def 'login as a member and try to delete an enrollment with shifts'() {
        given: 'a member'
        demoMemberLogin()

        when: 'the member deletes the enrollment'
        webClient.delete()
                .uri("/enrollments/" + enrollmentId)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then: "check response status"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN

        and: "check database"
        enrollmentRepository.count() == 1

        cleanup:
        deleteAll()
    }

    def 'login as an admin and try to delete an enrollment with shifts'() {
        given: 'an admin'
        demoAdminLogin()

        when: 'the admin deletes the enrollment'
        webClient.delete()
                .uri("/enrollments/" + enrollmentId)
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then: "check response status"
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN

        and: "check database"
        enrollmentRepository.count() == 1

        cleanup:
        deleteAll()
    }
}