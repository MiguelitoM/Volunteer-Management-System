package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;

import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.domain.Shift;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.domain.Activity;
import pt.ulisboa.tecnico.socialsoftware.humanaethica.activity.repository.ActivityRepository;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.HEException;
import static pt.ulisboa.tecnico.socialsoftware.humanaethica.exceptions.ErrorMessage.*;

import java.util.List;
import java.util.Comparator;


@Service
public class ShiftService {

    @Autowired
    private ShiftRepository shiftRepository;
    @Autowired
    private ActivityRepository activityRepository;

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public List<ShiftDto> getShiftsByActivity(Integer activityId) {
        // Handle cases ID is null and ID has no match
        if (activityId == null) throw  new HEException(ACTIVITY_NOT_FOUND);
        activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        // Get all shifts for this activity
        List<ShiftDto> shifts = shiftRepository.getShiftsByActivity(activityId)
                                .stream().sorted(Comparator.comparing(Shift::getStartTime))      // sort the list of shifts by startTime
                                .map(shift -> new ShiftDto(shift)).toList();                     // the map() is to easily convert to DTO, and the others are to adjust typing as well


        return shifts;
    }

  
    // Transactional so that we can call getAlreadyBookedNum() without triggering lazy loading and throwing exceptions
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ShiftDto createShift(Integer activityId, ShiftDto shiftDto) {
        if (shiftDto == null) throw  new HEException(SHIFT_REQUIRES_INFORMATION);

        // Check that activityId is not null 
        if (activityId == null) throw  new HEException(ACTIVITY_NOT_FOUND);
        // Get the activity itself from the activityId (and check that the ID corresponds to an actual activity)
        Activity activity = activityRepository.findById(activityId).orElseThrow(() -> new HEException(ACTIVITY_NOT_FOUND, activityId));

        Shift newShift = new Shift(activity, shiftDto);

        // Store in the database
        shiftRepository.save(newShift);

        ShiftDto newShiftDto = new ShiftDto(newShift);
        return newShiftDto;
    }
    
}
