package pt.ulisboa.tecnico.socialsoftware.humanaethica.participation;

import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ACTIVITY_NOT_FOUND;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.ENROLLMENT_NOT_FOUND;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_NOT_FOUND;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REQUIRES_ENROLLMENT;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REQUIRES_INFORMATION;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.PARTICIPATION_REQUIRES_SHIFT;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.SHIFT_NOT_FOUND;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.USER_NOT_FOUND;

import java.util.Comparator;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.repository.ActivityRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.config.HEPermissionEvaluator;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.domain.Participation;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.participation.dto.ParticipationDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.ShiftRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.domain.Enrollment;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.enrollment.EnrollmentRepository;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.user.domain.User;

import org.springframework.security.core.Authentication;


@Service
public class ParticipationService {
    @Autowired
    private ActivityRepository activityRepository;
    @Autowired
    private ParticipationRepository participationRepository;
    @Autowired
    private ShiftRepository shiftRepository;
    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private HEPermissionEvaluator permissionEvaluator;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ParticipationDto> getParticipationsByActivity(Integer activityId) {
        if (activityId == null) throw  new HEException(ACTIVITY_NOT_FOUND);
        activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        return participationRepository.getParticipationsByActivityId(activityId).stream()
                .sorted(Comparator.comparing(Participation::getAcceptanceDate))
                .map(participation -> new ParticipationDto(participation, User.Role.MEMBER))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ParticipationDto> getVolunteerParticipations(Integer userId) {
        if (userId == null) throw new HEException(USER_NOT_FOUND);

        return participationRepository.getParticipationsForVolunteerId(userId).stream()
                .sorted(Comparator.comparing(Participation::getAcceptanceDate))
                .map(participation -> new ParticipationDto(participation, User.Role.VOLUNTEER))
                .toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ParticipationDto memberRating(Integer participationId, ParticipationDto participationDto) {
        if (participationId == null) throw new HEException(PARTICIPATION_NOT_FOUND);
        Participation participation = participationRepository.findById(participationId).orElseThrow(() -> new HEException(PARTICIPATION_NOT_FOUND, participationId));

        participation.memberRating(participationDto);
        return new ParticipationDto(participation, User.Role.MEMBER);
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ParticipationDto volunteerRating(Integer participationId, ParticipationDto participationDto) {
        if (participationId == null) throw new HEException(PARTICIPATION_NOT_FOUND);
        Participation participation = participationRepository.findById(participationId).orElseThrow(() -> new HEException(PARTICIPATION_NOT_FOUND, participationId));

        participation.volunteerRating(participationDto);
        return new ParticipationDto(participation,  User.Role.VOLUNTEER);
    }



    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ParticipationDto createParticipation(Integer shiftId, Integer enrollmentId, ParticipationDto participationDto) {
        if (participationDto == null) throw  new HEException(PARTICIPATION_REQUIRES_INFORMATION);

        if (shiftId == null) throw new HEException(PARTICIPATION_REQUIRES_SHIFT);
        Shift shift = shiftRepository.findById(shiftId).orElseThrow(() -> new HEException(SHIFT_NOT_FOUND));

        if (enrollmentId == null) throw new HEException(PARTICIPATION_REQUIRES_ENROLLMENT);
        Enrollment enrollment = enrollmentRepository.findById(enrollmentId).orElseThrow(() -> new HEException(ENROLLMENT_NOT_FOUND));

        // permission check for the activityId -> full authorization together with controller is hasRole('ROLE_MEMBER') and hasPermission(#activityId, 'ACTIVITY.MEMBER'))")
        if (SecurityContextHolder.getContext().getAuthentication() != null) {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if(!permissionEvaluator.hasPermission(auth, shift.getActivity().getId(), "ACTIVITY.MEMBER")) {
                throw new org.springframework.security.access.AccessDeniedException("Forbidden");
            }
        }
        
        Participation participation = new Participation(enrollment, shift, participationDto);

        participationRepository.save(participation);
        enrollment.setParticipation(participation);             // must be done here, after save, otherwise Transient error will occur

        return new ParticipationDto(participation, User.Role.MEMBER);
    }


    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ParticipationDto deleteParticipation(Integer participationId) {
        if (participationId == null) throw new HEException(PARTICIPATION_NOT_FOUND);
        Participation participation = participationRepository.findById(participationId)
                .orElseThrow(() -> new HEException(PARTICIPATION_NOT_FOUND, participationId));

        participation.delete();
        participationRepository.delete(participation);
        return new ParticipationDto(participation,  User.Role.VOLUNTEER);
    }
}
