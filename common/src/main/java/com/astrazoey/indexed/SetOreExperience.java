package com.astrazoey.indexed;

import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;

/** Implemented on {@link DropExperienceBlock} by OreBlockMixin so ores can be given an XP range. */
public interface SetOreExperience {

    static void set(Block oreBlock, IntProvider intProvider) {
        if (oreBlock instanceof DropExperienceBlock) {
            ((SetOreExperience) oreBlock).indexed$setExperience(intProvider);
        }
    }

    void indexed$setExperience(IntProvider intProvider);
}
