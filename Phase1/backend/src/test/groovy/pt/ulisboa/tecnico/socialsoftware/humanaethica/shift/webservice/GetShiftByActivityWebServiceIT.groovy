package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.webservice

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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.institution.domain.Institution
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User

import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GetShiftsByActivityWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity

    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1,ACTIVITY_REGION_1,5,ACTIVITY_DESCRIPTION_1,
                ONE_DAY_AGO, NOW, IN_THREE_DAYS,null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        def shiftDto1 = new ShiftDto()
        shiftDto1.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto1.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto1.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto1.location = SHIFT_LOCATION_1

        def shiftDto2 = new ShiftDto()
        shiftDto2.startTime = DateHandler.toISOString(IN_ONE_DAY)
        shiftDto2.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto2.participantsLimit = PARTICIPANTS_LIMIT_3
        shiftDto2.location = SHIFT_LOCATION_2
        
        and:
        createShift(activity, shiftDto1)
        createShift(activity, shiftDto2)
    }


    // Requirement: Any user, registered or non-registered, can get the list of shifts of an activity

    def 'member gets two shifts'() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.get()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        response.size() == 2
        // Checking the location attribute is enough to differentiate them
        response.get(0).location == SHIFT_LOCATION_1
        response.get(1).location == SHIFT_LOCATION_2
    }
    
    // This completes the checks for registered users
    def 'non member gets two shifts'() {
        given:
        def otherInstitution = new Institution(INSTITUTION_1_NAME, INSTITUTION_1_EMAIL, INSTITUTION_1_NIF)
        institutionRepository.save(otherInstitution)
        createMember(USER_3_NAME,USER_3_USERNAME,USER_3_PASSWORD,USER_3_EMAIL, AuthUser.Type.NORMAL, otherInstitution, User.State.APPROVED)
        normalUserLogin(USER_3_USERNAME, USER_3_PASSWORD)

        when:
        def response = webClient.get()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        response.size() == 2
        // Checking the location attribute is enough to differentiate them
        response.get(0).location == SHIFT_LOCATION_1
        response.get(1).location == SHIFT_LOCATION_2
    }
    
    def 'non registered user gets two shifts'() {
        when:
        def response = webClient.get()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        response.size() == 2
        // Checking the location attribute is enough to differentiate them
        response.get(0).location == SHIFT_LOCATION_1
        response.get(1).location == SHIFT_LOCATION_2
    }

    def 'activity does not exist'() {
        given:
        demoMemberLogin()

        when:
        def response = webClient.get()
                .uri('/activities/' + 222 + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .retrieve()
                .bodyToFlux(ShiftDto.class)
                .collectList()
                .block()

        then:
        def error = thrown(WebClientResponseException)
        // Error is BAD REQUEST (unlike with Enrollment or Participation) because here there are no authorization checks
        // So the error that is thrown is a ACTIVITY_NOT_FOUND directly, which converts to BAD REQUEST (just like with GetAssessmentsTest)
        error.statusCode == HttpStatus.BAD_REQUEST
    }
}
