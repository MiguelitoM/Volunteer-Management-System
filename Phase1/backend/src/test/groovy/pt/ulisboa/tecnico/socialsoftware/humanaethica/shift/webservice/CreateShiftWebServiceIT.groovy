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
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User

import pt.ulisboa.tecnico.socialsoftware.humanaethica.utils.DateHandler
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift

import java.time.temporal.ChronoUnit


@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CreateShiftWebServiceIT extends SpockTest {
    @LocalServerPort
    private int port

    def activity
    def shiftDto


    def setup() {
        deleteAll()

        webClient = WebClient.create("http://localhost:" + port)
        headers = new HttpHeaders()
        headers.setContentType(MediaType.APPLICATION_JSON)

        def institution = institutionService.getDemoInstitution()

        def activityDto = createActivityDto(ACTIVITY_NAME_1, ACTIVITY_REGION_1, 3, ACTIVITY_DESCRIPTION_1,
                NOW.minusDays(1), NOW, IN_THREE_DAYS, null)

        activity = new Activity(activityDto, institution, new ArrayList<>())
        activityRepository.save(activity)

        activity.setStartingDate(NOW)
        activity.setEndingDate(IN_THREE_DAYS)
        activity.setApplicationDeadline(NOW.minusDays(1))
        activityRepository.save(activity)

        shiftDto = new ShiftDto()
        // IDs for classes are automatically created by the Java Persistence API
        shiftDto.startTime = DateHandler.toISOString(IN_ONE_DAY)        // shift times must be within activity timeframe
        shiftDto.endTime = DateHandler.toISOString(IN_TWO_DAYS)
        shiftDto.participantsLimit = PARTICIPANTS_LIMIT_1
        shiftDto.location = SHIFT_LOCATION_1
        shiftDto.activityId = activity.id

    }

    def 'create shift'() {
        given:
        // must be member of Institution of activity (institution already owns activity so member of institution is enough)
        demoMemberLogin()

        when:
        def response = webClient.post()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then:
        // Compare response attributes
        response.startTime == DateHandler.toISOString(IN_ONE_DAY)   // We get a ShiftDto as a response so we use ISO8601 for dates
        response.endTime == DateHandler.toISOString(IN_TWO_DAYS)
        response.location == SHIFT_LOCATION_1
        response.activityId == activity.id
        and:
        // Check if shift was correctly saved in repository 
        shiftRepository.findAll().size() == 1
        def storedShift = shiftRepository.findAll().get(0)

        // In the webservice tests we are storing in the actual database and the LocalDateTimes leave the memory
        // This makes the database roundup and lose nanosecond precision so comparing to the LocalDateTime afterwards will fail unless we adjust and truncate
        storedShift.startTime.truncatedTo(ChronoUnit.SECONDS) == IN_ONE_DAY.truncatedTo(ChronoUnit.SECONDS)        // shiftDto stores in ISO8601 but shift stores in LocalDateTime directly
        storedShift.endTime.truncatedTo(ChronoUnit.SECONDS) == IN_TWO_DAYS.truncatedTo(ChronoUnit.SECONDS)
        storedShift.participantsLimit == PARTICIPANTS_LIMIT_1
        storedShift.location == SHIFT_LOCATION_1
        storedShift.activity.getId() == activity.id

        cleanup:
        deleteAll()
    }

    def 'create shift with error'() {
        given:
        demoMemberLogin()
        and:
        // We purposefully set an attribute to violate an invariant
        shiftDto.location = "a".repeat(19)          // location length must be between 20 and 200

        when:
        def response = webClient.post()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.BAD_REQUEST
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    // Check that server doesnt allow when an admin tries to create a shift
    def 'admin cannot create shift'() {
        given:
        demoAdminLogin()

        when:
        def response = webClient.post()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }

    // Check that server doesnt allow when a volunteer tries to create a shift
    def 'volunteer cannot create shift'() {
        given:
        demoVolunteerLogin()

        when:
        def response = webClient.post()
                .uri('/activities/' + activity.id + '/shifts')
                .headers(httpHeaders -> httpHeaders.putAll(headers))
                .bodyValue(shiftDto)
                .retrieve()
                .bodyToMono(ShiftDto.class)
                .block()

        then:
        def error = thrown(WebClientResponseException)
        error.statusCode == HttpStatus.FORBIDDEN
        shiftRepository.count() == 0

        cleanup:
        deleteAll()
    }
}
