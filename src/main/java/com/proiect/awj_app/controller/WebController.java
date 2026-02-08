/** Controller-ul principal MVC care gestionează rutele HTTP și randarea paginilor Thymeleaf (Dashboard, Board, Detalii).
 * @author Corbeanu Tudor-Nicolae
 * @version 16 Decembrie 2025
 */

package com.proiect.awj_app.controller;

import com.proiect.awj_app.model.Activity;
import com.proiect.awj_app.model.ActivityItem;
import com.proiect.awj_app.model.User;
import com.proiect.awj_app.service.ActivityService;
import com.proiect.awj_app.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

@Controller
public class WebController {

    private final ActivityService activityService;
    private final UserService userService;

    private static final String MSG_SUCCESS_DELETE = "Activitatea a fost stearsa permanent.";
    private static final String MSG_CONFIRM_DELETE = "Esti sigur ca vrei sa stergi? Actiunea este gestionata din backend.";
    private static final String MSG_MODAL_TITLE = "Confirmare Stergere";
    private static final String MSG_MODAL_BODY = "Esti sigur ca vrei sa stergi aceasta activitate? Actiunea este ireversibila si este gestionata din backend.";

    public WebController(ActivityService activityService, UserService userService) {
        this.activityService = activityService;
        this.userService = userService;
    }

    @GetMapping("/login")
    public String showLoginForm(Principal principal) {
        if (principal != null) return "redirect:/activities";
        return "login";
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model, Principal principal) {
        if (principal != null) return "redirect:/activities";
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute User user, RedirectAttributes redirectAttributes) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Username obligatoriu!");
            return "redirect:/register";
        }
        try {
            userService.registerUser(user);
            redirectAttributes.addFlashAttribute("successMessage", "Cont creat cu succes!");
            return "redirect:/login";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eroare: " + e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/activities")
    public String showActivities(Model model, Principal principal,
                                 @RequestParam(required = false, defaultValue = "ALL") String filter,
                                 @RequestParam(required = false, defaultValue = "NONE") String sort) {

        long startTime = System.currentTimeMillis();
        String username = principal.getName();

        List<Activity> rawActivities = activityService.getAllActivitiesForUser(username);

        model.addAttribute("statsTotal", rawActivities.size());
        model.addAttribute("statsProgress", activityService.getGlobalProgress(rawActivities));
        model.addAttribute("statsSoonest", activityService.getSoonestDeadlineTitle(rawActivities));
        model.addAttribute("statsComplex", activityService.getMostComplexActivityTitle(rawActivities));

        List<Activity> filteredList = activityService.filterActivities(rawActivities, filter);
        List<Activity> finalActivities = activityService.sortActivities(filteredList, sort);

        model.addAttribute("activities", finalActivities);
        model.addAttribute("username", username);
        model.addAttribute("currentFilter", filter);
        model.addAttribute("currentSort", sort);
        model.addAttribute("deleteConfirmText", MSG_CONFIRM_DELETE);

        long endTime = System.currentTimeMillis();
        System.out.println("PERFORMANTA: " + (endTime - startTime) + " ms");

        return "activities";
    }

    @GetMapping("/activities/ask-delete/{id}")
    public String askDelete(@PathVariable Long id, Model model, Principal principal) {
        loadActivities(model, principal);
        model.addAttribute("deleteModalActive", true);
        model.addAttribute("deleteId", id);
        model.addAttribute("modalTitle", MSG_MODAL_TITLE);
        model.addAttribute("modalBody", MSG_MODAL_BODY);
        return "activities";
    }

    @GetMapping("/activities/delete/{id}")
    public String deleteActivity(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            activityService.deleteActivity(id);
            redirectAttributes.addFlashAttribute("successMessage", MSG_SUCCESS_DELETE);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eroare la stergere.");
        }
        return "redirect:/activities";
    }

    @GetMapping("/activities/status/{id}")
    public String changeStatus(@PathVariable Long id, @RequestParam String status, RedirectAttributes redirectAttributes) {
        try {
            activityService.changeActivityStatus(id, status);

            String msg = "Status actualizat.";
            if ("FINALIZATA".equals(status)) msg = "Felicitari! Activitate finalizata.";

            redirectAttributes.addFlashAttribute("successMessage", msg);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }
        return "redirect:/activities/details/" + id;
    }

    @GetMapping("/activities/add")
    public String showAddForm(Model model) {
        model.addAttribute("activity", new Activity());
        return "add-activity";
    }

    @PostMapping("/activities/add")
    public String addActivity(@ModelAttribute Activity activity, Principal principal, RedirectAttributes redirectAttributes) {
        if (activity.getTitle() == null || activity.getTitle().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Titlul este obligatoriu!");
            return "redirect:/activities/add";
        }
        try {
            activityService.createActivity(activity, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Activitate salvata.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eroare interna.");
        }
        return "redirect:/activities";
    }


    @GetMapping("/activities/details/{id}")
    public String showDetails(@PathVariable Long id, Model model) {
        Activity activity = activityService.getActivityById(id);
        int progress = activityService.calculateProgress(activity);
        model.addAttribute("activity", activity);
        model.addAttribute("progress", progress);
        model.addAttribute("newItem", new ActivityItem());
        return "details";
    }

    @PostMapping("/activities/details/{id}/add-item")
    public String addActivityItem(@PathVariable Long id, @ModelAttribute("newItem") ActivityItem item, RedirectAttributes redirectAttributes) {
        if(item.getDescription() == null || item.getDescription().trim().isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Descrierea nu poate fi goala.");
            return "redirect:/activities/details/" + id;
        }

        try {
            activityService.addActivityItem(id, item);
            redirectAttributes.addFlashAttribute("successMessage", "Indicator adaugat.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return "redirect:/activities/details/" + id;
    }

    @GetMapping("/activities/items/toggle/{itemId}")
    public String toggleItem(@PathVariable Long itemId, HttpServletRequest request) {
        activityService.toggleItemCompletion(itemId);
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/activities");
    }

    private void loadActivities(Model model, Principal principal) {
        String username = principal.getName();
        List<Activity> activities = activityService.getAllActivitiesForUser(username);
        model.addAttribute("activities", activities);
        model.addAttribute("username", username);
    }

    @GetMapping("/activities/edit/{id}")
    public String showEditForm(@PathVariable Long id, Model model) {
        Activity activity = activityService.getActivityById(id);

        if ("FINALIZATA".equals(activity.getStatus())) {
            return "redirect:/activities/details/" + id;
        }

        model.addAttribute("activity", activity);
        return "edit-activity";
    }


    @PostMapping("/activities/edit/{id}")
    public String updateActivity(@PathVariable Long id, @ModelAttribute Activity activity, RedirectAttributes redirectAttributes) {
        try {
            if (activity.getTitle() == null || activity.getTitle().trim().isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage", "Titlul este obligatoriu!");
                return "redirect:/activities/edit/" + id;
            }

            activityService.updateActivity(id, activity);
            redirectAttributes.addFlashAttribute("successMessage", "Activitate actualizată cu succes.");
            return "redirect:/activities/details/" + id;

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Eroare: " + e.getMessage());
            return "redirect:/activities/edit/" + id;
        }
    }
    @GetMapping("/")
    public String root() {
        return "redirect:/login";
    }

    @GetMapping("/board")
    public String showBoard(Model model, Principal principal) {
        String username = principal.getName();
        List<Activity> allActivities = activityService.getAllActivitiesForUser(username);

        List<Activity> listPlan = allActivities.stream().filter(a -> "PLANIFICATA".equals(a.getStatus())).toList();
        List<Activity> listProg = allActivities.stream().filter(a -> "IN_DESFASURARE".equals(a.getStatus())).toList();
        List<Activity> listSusp = allActivities.stream().filter(a -> "SUSPENDATA".equals(a.getStatus())).toList();
        List<Activity> listDone = allActivities.stream().filter(a -> "FINALIZATA".equals(a.getStatus())).toList();

        model.addAttribute("listPlan", listPlan);
        model.addAttribute("listProg", listProg);
        model.addAttribute("listSusp", listSusp);
        model.addAttribute("listDone", listDone);

        model.addAttribute("countPlan", listPlan.size());
        model.addAttribute("countProg", listProg.size());
        model.addAttribute("countSusp", listSusp.size());
        model.addAttribute("countDone", listDone.size());

        return "board";
    }
}