package com.possible_triangle.sliceanddice.client;

import com.possible_triangle.sliceanddice.slicer.SlicerBlockEntity;
import com.zurrtum.create.client.foundation.blockEntity.behaviour.tooltip.KineticTooltipBehaviour;
import com.zurrtum.create.client.catnip.lang.FontHelper;
import com.zurrtum.create.client.foundation.item.TooltipHelper;
import com.zurrtum.create.client.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;

import java.util.List;

public class SlicerTooltip extends KineticTooltipBehaviour<SlicerBlockEntity> {

    public SlicerTooltip(SlicerBlockEntity be) {
        super(be);
    }

    @Override
    public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (super.addToTooltip(tooltip, isPlayerSneaking)) {
            return true;
        }
        if (blockEntity.correctDirection() || blockEntity.getSpeed() == 0) {
            return false;
        }
        CreateLang.builder("sliceanddice").translate("tooltip.rotationDirection")
            .style(ChatFormatting.GOLD).forGoggles(tooltip);
        Component hint = Component.translatable("sliceanddice.gui.contraptions.wrong_direction",
            I18n.get(blockEntity.getBlockState().getBlock().getDescriptionId()));
        TooltipHelper.cutTextComponent(hint, FontHelper.Palette.GRAY_AND_WHITE)
            .forEach(line -> CreateLang.builder().add(line.copy()).forGoggles(tooltip));
        return true;
    }
}
