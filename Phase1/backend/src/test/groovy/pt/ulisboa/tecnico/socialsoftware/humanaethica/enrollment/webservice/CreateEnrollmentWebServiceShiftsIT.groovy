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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.dto.EnrollmentDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreateEnrollmentWebServiceShiftsIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def enrollmentDto
    def shift1
    def shift2

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                IN_ONE_DAY, IN_TWO_DAYS,IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def shiftDto1 = new ShiftDto()
        shiftDto1.startTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto1.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(1))
        shiftDto1.participantsLimit = 1
        shiftDto1.location = SHIFT_LOCATION_1
        shift1 = new Shift(activity, shiftDto1)
        shiftRepository.save(shift1)

        def shiftDto2 = new ShiftDto()
        shiftDto2.startTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(2))
        shiftDto2.endTime = DateHandler.toISOString(IN_TWO_DAYS.plusHours(3))
        shiftDto2.participantsLimit = 1
        shiftDto2.location = SHIFT_LOCATION_2
        shift2 = new Shift(activity, shiftDto2)
        shiftRepository.save(shift2)

        enrollmentDto = new EnrollmentDto()
        enrollmentDto.motivation = ENROLLMENT_MOTIVATION_1
        enrollmentDto.shiftIds = [shift1.id, shift2.id]
    }

    def "create enrollment with shifts"() {
        given:
        demoVolunteerLogin()

        when:
        def response = webClient.post()
                .uri('/enrollments')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(enrollmentDto)
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then:
        response.motivation == ENROLLMENT_MOTIVATION_1
        and:
        enrollmentRepository.getEnrollmentsByActivityId(activity.id).size() == 1
        def storedEnrollment = enrollmentRepository.getEnrollmentsByActivityId(activity.id).get(0)
        storedEnrollment.motivation == ENROLLMENT_MOTIVATION_1

        cleanup:
        deleteAll()
    }

    def 'volunteer create enrollment with error'() {
        given:
        demoVolunteerLogin()
        and:
        enrollmentDto.motivation = null

        when:
        def response = webClient.post()
                .uri('/enrollments')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(enrollmentDto)
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        enrollmentRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def 'member cannot create enrollment'() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/enrollments')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(enrollmentDto)
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        enrollmentRepository.count() == 0

        cleanup:
        deleteAll()
    }

    def 'admin cannot create enrollment'() {
        given:
        demoAdminLogin()

        when:
        def response = webClient.post()
                .uri('/enrollments')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(enrollmentDto)
                .retrieve()
                .bodyToMono(EnrollmentDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        enrollmentRepository.count() == 0

        cleanup:
        deleteAll()
    }
}