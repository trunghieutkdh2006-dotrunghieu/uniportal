package vn.edu.uniportal.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import vn.edu.uniportal.service.BusinessException;
import vn.edu.uniportal.web.admin.EntityAdmin;
import vn.edu.uniportal.web.ui.Detail;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Khung CRUD dùng chung cho mọi danh mục quản trị (/admin/{key}). */
@Controller
@RequestMapping("/admin")
public class AdminCrudController {

    private final Map<String, EntityAdmin> admins = new LinkedHashMap<>();

    public AdminCrudController(List<EntityAdmin> list) {
        for (EntityAdmin a : list) admins.put(a.key(), a);
    }

    private EntityAdmin admin(String key) {
        EntityAdmin a = admins.get(key);
        if (a == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return a;
    }

    @GetMapping("/{key}")
    public String list(@PathVariable String key,
                       @RequestParam(required = false) String q,
                       @RequestParam(required = false) String filter,
                       Model m) {
        EntityAdmin a = admin(key);
        m.addAttribute("active", key);
        m.addAttribute("pageTitle", a.title());
        m.addAttribute("title", a.title());
        m.addAttribute("base", "/admin/" + key);
        m.addAttribute("headers", a.headers());
        m.addAttribute("rows", a.rows(q, filter));
        m.addAttribute("q", q == null ? "" : q);
        m.addAttribute("filter", filter == null ? "" : filter);
        m.addAttribute("filterLabel", a.filterLabel());
        m.addAttribute("filterOptions", a.filterOptions());
        m.addAttribute("canCreate", a.creatable());
        m.addAttribute("canView", a.viewable());
        m.addAttribute("canEdit", a.editable());
        m.addAttribute("canDelete", a.deletable());
        m.addAttribute("deleteLabel", a.deleteLabel());
        return "admin/list";
    }

    @GetMapping("/{key}/new")
    public String newForm(@PathVariable String key, Model m) {
        return renderForm(m, admin(key), key, null, null, null);
    }

    @PostMapping("/{key}/new")
    public String create(@PathVariable String key, @RequestParam Map<String, String> params,
                         Model m, RedirectAttributes ra) {
        return submit(key, null, params, m, ra);
    }

    @GetMapping("/{key}/{id:\\d+}")
    public String detail(@PathVariable String key, @PathVariable Long id, Model m) {
        EntityAdmin a = admin(key);
        Detail d = a.detail(id);
        m.addAttribute("active", key);
        m.addAttribute("pageTitle", d.getTitle());
        m.addAttribute("title", d.getTitle());
        m.addAttribute("detail", d);
        m.addAttribute("base", "/admin/" + key);
        m.addAttribute("id", id);
        m.addAttribute("canEdit", a.editable());
        m.addAttribute("canDelete", a.deletable());
        m.addAttribute("deleteLabel", a.deleteLabel());
        return "admin/detail";
    }

    @GetMapping("/{key}/{id:\\d+}/edit")
    public String editForm(@PathVariable String key, @PathVariable Long id, Model m) {
        return renderForm(m, admin(key), key, id, null, null);
    }

    @PostMapping("/{key}/{id:\\d+}/edit")
    public String update(@PathVariable String key, @PathVariable Long id,
                         @RequestParam Map<String, String> params, Model m, RedirectAttributes ra) {
        return submit(key, id, params, m, ra);
    }

    @PostMapping("/{key}/{id:\\d+}/delete")
    public String delete(@PathVariable String key, @PathVariable Long id, RedirectAttributes ra) {
        EntityAdmin a = admin(key);
        try {
            a.delete(id);
            ra.addFlashAttribute("msg", "enrollments".equals(key) ? "Đã hủy đăng ký học phần." : "Đã xóa thành công.");
        } catch (DataIntegrityViolationException ex) {
            ra.addFlashAttribute("error", "Không thể xóa vì dữ liệu đang được sử dụng ở nơi khác.");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/" + key;
    }

    private String submit(String key, Long id, Map<String, String> params, Model m, RedirectAttributes ra) {
        EntityAdmin a = admin(key);
        try {
            a.save(id, params);
            ra.addFlashAttribute("msg", "Đã lưu dữ liệu thành công.");
            return "redirect:/admin/" + key;
        } catch (BusinessException ex) {
            return renderForm(m, a, key, id, params, ex.getMessage());
        } catch (DataIntegrityViolationException ex) {
            return renderForm(m, a, key, id, params, "Dữ liệu bị trùng hoặc không hợp lệ.");
        }
    }

    private String renderForm(Model m, EntityAdmin a, String key, Long id, Map<String, String> values, String error) {
        m.addAttribute("active", key);
        m.addAttribute("pageTitle", a.title());
        m.addAttribute("title", (id == null ? "Thêm " : "Chỉnh sửa ") + a.itemName());
        m.addAttribute("fields", a.fields(id, values));
        m.addAttribute("action", id == null ? "/admin/" + key + "/new" : "/admin/" + key + "/" + id + "/edit");
        m.addAttribute("cancelUrl", "/admin/" + key);
        m.addAttribute("error", error);
        return "admin/form";
    }
}
