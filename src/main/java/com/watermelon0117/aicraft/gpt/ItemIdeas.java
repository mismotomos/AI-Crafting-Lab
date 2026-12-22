package com.watermelon0117.aicraft.gpt;

import com.watermelon0117.aicraft.gpt.opanai.BaseGPTIdeaGeneratorwParser;
import com.watermelon0117.aicraft.gpt.GeneratedItemClassRegistry;
import net.minecraft.network.FriendlyByteBuf;

public class ItemIdeas {
    public String[] id = new String[3];
    public String[] names = new String[3];
    public boolean[] mechanicFound = new boolean[3];
    public String[] mechanicDescriptions = new String[3];

    public ItemIdeas() {
        for (int i = 0; i < 3; i++) {
            id[i] = "";
            names[i] = "";
            mechanicFound[i] = false;
            mechanicDescriptions[i] = "Механика ещё не проверена.";
        }
    }

    public ItemIdeas(BaseGPTIdeaGeneratorwParser.ItemResult itemResult) {
        this();
        for (int i = 0; i < 3; i++) {
            id[i] = itemResult.items.get(i);
            names[i] = itemResult.translated.get(i);
        }
    }

    public ItemIdeas(FriendlyByteBuf buf) {
        for (int i = 0; i < 3; i++) id[i] = buf.readUtf(256);
        for (int i = 0; i < 3; i++) names[i] = buf.readUtf(512);
        for (int i = 0; i < 3; i++) mechanicFound[i] = buf.readBoolean();
        for (int i = 0; i < 3; i++) mechanicDescriptions[i] = buf.readUtf(512);
    }

    public void analyzeMechanics() {
        for (int i = 0; i < 3; i++) {
            GeneratedItemClassRegistry.MechanicCheck check =
                    GeneratedItemClassRegistry.checkConceptMechanic(id[i]);
            mechanicFound[i] = check.available();
            mechanicDescriptions[i] = check.description();
        }
    }

    public void write(FriendlyByteBuf buf) {
        for (int i = 0; i < 3; i++) buf.writeUtf(id[i], 256);
        for (int i = 0; i < 3; i++) buf.writeUtf(names[i], 512);
        for (int i = 0; i < 3; i++) buf.writeBoolean(mechanicFound[i]);
        for (int i = 0; i < 3; i++) buf.writeUtf(mechanicDescriptions[i], 512);
    }
}
