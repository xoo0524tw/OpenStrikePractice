package ga.strikepractice.fights.savedfights;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.InstanceCreator;

import ga.strikepractice.StrikePractice;
import ga.strikepractice.fightinventory.FightInventory;

import org.bukkit.configuration.serialization.ConfigurationSerializable;

public final class SavedFightKt {
    public static final Gson createGson() {
        InstanceCreator<FightInventory> inventory = type -> new FightInventory(StrikePractice.getInstance());
        return new GsonBuilder()
                .registerTypeAdapter(FightInventory.class, inventory)
                .registerTypeHierarchyAdapter(ConfigurationSerializable.class, SerializableDeserializer.instance)
                .registerTypeHierarchyAdapter(ConfigurationSerializable.class, SerializableSerializer.instance)
                .create();
    }
}
