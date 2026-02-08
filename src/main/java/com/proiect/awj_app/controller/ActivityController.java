/** Controller pentru gestionarea activitatilor (REST API)
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */
package com.proiect.awj_app.controller;

import com.proiect.awj_app.model.Activity;
import com.proiect.awj_app.model.ActivityItem;
import com.proiect.awj_app.service.ActivityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;


@RestController
@RequestMapping("/api/activities")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping
    public List<Activity> getUserActivities(Principal principal) {
        return activityService.getAllActivitiesForUser(principal.getName());
    }

    @PostMapping
    public Activity createActivity(@RequestBody Activity activity, Principal principal) {
        return activityService.createActivity(activity, principal.getName());
    }

    @PostMapping("/{activityId}/items")
    public ResponseEntity<?> addProgressItem(@PathVariable Long activityId, @RequestBody ActivityItem item) {
        Activity activity = activityService.getActivityById(activityId);
        if (activity == null) return ResponseEntity.notFound().build();

        // Adaugam item-ul
        activity.addIndicator(item);
        activityService.saveActivity(activity);

        return ResponseEntity.ok(activity);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteActivity(@PathVariable Long id) {
        activityService.deleteActivity(id);
        return ResponseEntity.ok("Activitate stearsa cu succes.");
    }

    @GetMapping("/{id}/progress")
    public ResponseEntity<Integer> getProgress(@PathVariable Long id) {
        Activity activity = activityService.getActivityById(id);
        if(activity == null) return ResponseEntity.notFound().build();

        int progress = activityService.calculateProgress(activity);
        return ResponseEntity.ok(progress);
    }

}