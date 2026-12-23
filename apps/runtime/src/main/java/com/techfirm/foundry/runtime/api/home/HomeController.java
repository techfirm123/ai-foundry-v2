package com.techfirm.foundry.runtime.api.home;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

  @GetMapping("/")
  public String home() {
    return "redirect:/agentverse/";
  }

  @GetMapping({"/agentverse", "/agentverse/"})
  public String agentVerse() {
    return "forward:/agentverse/index.html";
  }

  @GetMapping({"/studio", "/studio/"})
  public String foundryStudio() {
    return "forward:/studio/index.html";
  }
}
