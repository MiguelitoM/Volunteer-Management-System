package pt.ulisboa.tecnico.socialsoftware.humanaethica.shift;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import pt.ulisboa.tecnico.socialsoftware.humanaethica.shift.dto.ShiftDto;

import java.security.Principal;
import java.util.List;

@RestController()
@RequestMapping("/activities/{activityId}")
public class ShiftController {
    @Autowired
    ShiftService shiftService;

    // is a GET request
    @GetMapping("/shifts")
    // no PreAuthorize because any user, registered or not, can get the list of shifts
    public List<ShiftDto> getShiftsByActivity(@PathVariable Integer activityId) {
        return shiftService.getShiftsByActivity(activityId);

    }



    // is a POST request
    @PostMapping("/shifts")
    // Only a member of the institution of the activity can define their shift -> is member of institution + is member of this activity
    @PreAuthorize("(hasRole('ROLE_MEMBER')) and hasPermission(#activityId, 'ACTIVITY.MEMBER')")
    // Principal represents, in memory, the user interacting with the service
    public ShiftDto createShift(Principal principal, @PathVariable Integer activityId, @Valid @RequestBody ShiftDto shiftDto) {
        return shiftService.createShift(activityId, shiftDto);
    }

}
