package com.surf.surfspot;

import com.surf.surfspot.service.EquipmentService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@Controller
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping("/equipments")
    public String listEquipments(
            @RequestParam(required = false) String shopId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) String keyword,
            Model model
    ) {
        model.addAttribute("shops", equipmentService.getShops());
        model.addAttribute("types", equipmentService.getTypes());
        model.addAttribute("selectedShop", shopId);
        model.addAttribute("selectedType", type);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("keyword", keyword);
        model.addAttribute("equipments", equipmentService.search(
                shopId,
                type,
                status,
                maxPrice,
                keyword
        ));

        return "equipment/list";
    }
}
