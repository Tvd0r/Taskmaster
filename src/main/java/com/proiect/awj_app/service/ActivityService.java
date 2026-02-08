/** Serviciu care conține logica de business pentru crearea, filtrarea, sortarea și procesarea statistică a activităților.
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app.service;

import com.proiect.awj_app.model.Activity;
import com.proiect.awj_app.model.ActivityItem;
import com.proiect.awj_app.model.User;
import com.proiect.awj_app.repository.ActivityItemRepository;
import com.proiect.awj_app.repository.ActivityRepository;
import com.proiect.awj_app.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final UserRepository userRepository;
    private final ActivityItemRepository activityItemRepository;

    public ActivityService(ActivityRepository activityRepository,
                           UserRepository userRepository,
                           ActivityItemRepository activityItemRepository) {
        this.activityRepository = activityRepository;
        this.userRepository = userRepository;
        this.activityItemRepository = activityItemRepository;
    }

    public List<Activity> getAllActivitiesForUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        return activityRepository.findByUserId(user.getId());
    }

    public Activity createActivity(Activity activity, String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        activity.setUser(user);

        if (activity.getStartDate() != null && activity.getStartDate().isAfter(java.time.LocalDateTime.now())) {
            activity.setStatus("PLANIFICATA");
        } else {
            activity.setStatus("IN_DESFASURARE");
        }

        if(activity.getRecurrence() == null) activity.setRecurrence("NONE");

        if (activity.getProgressIndicators() != null) {
            List<ActivityItem> validItems = activity.getProgressIndicators().stream()
                    .filter(item -> item.getDescription() != null && !item.getDescription().trim().isEmpty())
                    .peek(item -> {
                        item.setActivity(activity);
                        item.setCompleted(false);
                    })
                    .collect(java.util.stream.Collectors.toList());

            activity.setProgressIndicators(validItems);
        }

        return activityRepository.save(activity);
    }

    public void updateActivity(Long id, Activity updatedActivity) {
        Activity existingActivity = activityRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Activitatea nu există!"));
        if ("FINALIZATA".equals(existingActivity.getStatus())) {
            throw new RuntimeException("Nu poți modifica o activitate finalizată!");
        }

        existingActivity.setTitle(updatedActivity.getTitle());
        existingActivity.setDescription(updatedActivity.getDescription());
        existingActivity.setEndDate(updatedActivity.getEndDate());
        existingActivity.setStartDate(updatedActivity.getStartDate());
        existingActivity.setRecurrence(updatedActivity.getRecurrence());
        existingActivity.setCategory(updatedActivity.getCategory());

        activityRepository.save(existingActivity);
    }

    public void deleteActivity(Long activityId) {
        activityRepository.deleteById(activityId);
    }

    public Activity getActivityById(Long id) {
        return activityRepository.findById(id).orElse(null);
    }

    public Activity saveActivity(Activity activity) {
        return activityRepository.save(activity);
    }

    public void addActivityItem(Long activityId, ActivityItem item) {
        Activity activity = getActivityById(activityId);
        if (activity != null) {
            if ("FINALIZATA".equals(activity.getStatus())) {
                throw new RuntimeException("Activitatea este finalizată. Nu mai poți adăuga indicatori noi.");
            }

            item.setActivity(activity);
            item.setCompleted(false);
            item.setId(null);
            activityItemRepository.save(item);
        }
    }

    public void toggleItemCompletion(Long itemId) {
        ActivityItem item = activityItemRepository.findById(itemId).orElse(null);
        if (item != null) {
            item.setCompleted(!item.isCompleted());
            activityItemRepository.save(item);
        }
    }

    public int calculateProgress(Activity activity) {
        List<ActivityItem> items = activity.getProgressIndicators();
        if (items == null || items.isEmpty()) {
            return 0;
        }
        long completedCount = items.stream().filter(ActivityItem::isCompleted).count();
        return (int) ((completedCount * 100) / items.size());
    }

    public void changeActivityStatus(Long activityId, String newStatus) {
        Activity activity = activityRepository.findById(activityId).orElse(null);
        if (activity == null) return;

        if ("FINALIZATA".equals(newStatus)) {

            if (activity.getProgressIndicators() != null && !activity.getProgressIndicators().isEmpty()) {
                boolean hasIncompleteItems = activity.getProgressIndicators().stream()
                        .anyMatch(item -> !item.isCompleted());

                if (hasIncompleteItems) {
                    throw new RuntimeException("Nu poți finaliza! Mai ai pași de îndeplinit din listă.");
                }
            }
            activity.setEndDate(java.time.LocalDateTime.now());
        }

        if ("IN_DESFASURARE".equals(newStatus) && "PLANIFICATA".equals(activity.getStatus())) {
            activity.setStartDate(java.time.LocalDateTime.now());
        }

        if ("FINALIZATA".equals(newStatus) && !"FINALIZATA".equals(activity.getStatus())) {
            handleRecurrence(activity);
        }

        activity.setStatus(newStatus);
        activityRepository.save(activity);
    }

    private void handleRecurrence(Activity oldActivity) {
        if (oldActivity.getRecurrence() == null || "NONE".equals(oldActivity.getRecurrence())) {
            return;
        }

        Activity nextActivity = new Activity();
        nextActivity.setTitle(oldActivity.getTitle());
        nextActivity.setDescription(oldActivity.getDescription());
        nextActivity.setStatus("PLANIFICATA");
        nextActivity.setUser(oldActivity.getUser());
        nextActivity.setRecurrence(oldActivity.getRecurrence());

        if ("ZILNIC".equals(oldActivity.getRecurrence())) {
            nextActivity.setStartDate(oldActivity.getStartDate().plusDays(1));
            nextActivity.setEndDate(oldActivity.getEndDate().plusDays(1));
        } else if ("SAPTAMANAL".equals(oldActivity.getRecurrence())) {
            nextActivity.setStartDate(oldActivity.getStartDate().plusWeeks(1));
            nextActivity.setEndDate(oldActivity.getEndDate().plusWeeks(1));
        }

        activityRepository.save(nextActivity);
    }

    public List<Activity> filterActivities(List<Activity> activities, String statusFilter) {
        if (statusFilter == null || "ALL".equals(statusFilter)) {
            return activities;
        }
        return activities.stream()
                .filter(a -> a.getStatus().equals(statusFilter))
                .toList();
    }

    public List<Activity> sortActivities(List<Activity> activities, String sortCriteria) {
        if (sortCriteria == null || "NONE".equals(sortCriteria)) {
            return activities;
        }

        List<Activity> sortedList = new java.util.ArrayList<>(activities);

        if ("DEADLINE_ASC".equals(sortCriteria)) {
            sortedList.sort(java.util.Comparator.comparing(Activity::getEndDate,
                    java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder())));
        } else if ("DEADLINE_DESC".equals(sortCriteria)) {
            sortedList.sort(java.util.Comparator.comparing(Activity::getEndDate,
                    java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder())));
        } else if ("TITLE".equals(sortCriteria)) {
            sortedList.sort(java.util.Comparator.comparing(Activity::getTitle));
        }

        return sortedList;
    }

    public int getGlobalProgress(List<Activity> activities) {
        if (activities.isEmpty()) return 0;
        long completedCount = activities.stream()
                .filter(a -> "FINALIZATA".equals(a.getStatus()))
                .count();
        return (int) ((completedCount * 100) / activities.size());
    }

    public String getSoonestDeadlineTitle(List<Activity> activities) {
        return activities.stream()
                .filter(a -> a.getEndDate() != null && !"FINALIZATA".equals(a.getStatus()))
                .min(java.util.Comparator.comparing(Activity::getEndDate))
                .map(Activity::getTitle)
                .orElse("Niciun deadline activ");
    }

    public String getMostComplexActivityTitle(List<Activity> activities) {
        return activities.stream()
                .max(java.util.Comparator.comparingInt(a -> a.getProgressIndicators().size()))
                .map(Activity::getTitle)
                .orElse("-");
    }

    public void addProgressIndicator(Long activityId, ActivityItem item) {
        Activity activity = getActivityById(activityId);
        if (activity != null) {
            item.setActivity(activity);
            item.setCompleted(false);
            activityItemRepository.save(item);
        }
    }
    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 60000)
    public void checkAndStartScheduledActivities() {

        List<Activity> activitiesToStart = activityRepository.findAllByStatusAndStartDateBefore(
                "PLANIFICATA",
                java.time.LocalDateTime.now()
        );

        for (Activity activity : activitiesToStart) {
            activity.setStatus("IN_DESFASURARE");
            activityRepository.save(activity);
        }
    }

}