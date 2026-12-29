package com.dalict.nametagsenhancer;

import com.dalict.nametagsenhancer.modules.NametagsEnhancer;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class NametagsEnhancerAddon extends MeteorAddon {
    public static final String NAME = "Nametags Enhancer";
    public static final Logger LOG = LoggerFactory.getLogger("nametags-enhancer");

    @Override
    public void onInitialize() {
        LOG.info("Initializing {}", NAME);
        Modules.get().add(new NametagsEnhancer());
    }

    @Override
    public String getPackage() {
        return "com.dalict.nametagsenhancer";
    }
}
