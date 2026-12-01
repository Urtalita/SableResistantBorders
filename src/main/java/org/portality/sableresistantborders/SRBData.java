package org.portality.sableresistantborders;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.portality.sableresistantborders.field.GDMPState;

public class SRBData extends SavedData {

    public static SRBData create() {
        return new SRBData();
    }


    public static SRBData load(CompoundTag tag, HolderLookup.Provider lookupProvider) {
        SRBData data = create();

        if (tag.contains("QuestState", Tag.TAG_STRING)) {
            try {
                Sableresistantborders.gdmp.currentState = GDMPState.valueOf(tag.getString("gdmp"));
            } catch (IllegalArgumentException e) {

            }
        }

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putString("gdmp", Sableresistantborders.gdmp.currentState.name());
        return tag;
    }

    public static SRBData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(SRBData::create, SRBData::load),
                "sable_resistant_borders_data"
        );
    }


}
