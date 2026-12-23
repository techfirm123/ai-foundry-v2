package com.techfirm.foundry.runtime.api.home;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

  @GetMapping("/")
  public String home() {
    return "redirect:/studio/";
  }

  @GetMapping({"/agentverse", "/agentverse/"})
  public String agentVerse() {
    return "forward:/agentverse/index.html";
  }

  @GetMapping({"/studio", "/studio/"})
  public String foundryStudio() {
    return "forward:/studio/index.html";
  }

  @GetMapping({"/studio/model-lab", "/studio/model-lab/"})
  public String modelLaboratory() {
    return "forward:/studio/index.html";
  }
}
