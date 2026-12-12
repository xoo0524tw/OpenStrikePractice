package ga.strikepractice.utils.signgui;

import org.bukkit.Location;

public class SignUpdate {
    private Location location;
    private String[] text;

    public SignUpdate(Location location, String[] text) {
        this.location = location;
        this.text = text;
    }

    public Location getLocation() {
        return this.location;
    }

    public void setLocation(Location location) {
        this.location = location;
    }

    public String[] getText() {
        return this.text;
    }

    public void setText(String[] text) {
        this.text = text;
    }
}
