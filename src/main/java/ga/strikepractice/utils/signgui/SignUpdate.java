package ga.strikepractice.utils.signgui;

import org.bukkit.Location;

public class SignUpdate {
    private Location location;
    private String[] text;

    public SignUpdate(Location var1, String[] var2) {
        this.location = var1;
        this.text = var2;
    }

    public Location getLocation() {
        return this.location;
    }

    public void setLocation(Location var1) {
        this.location = var1;
    }

    public String[] getText() {
        return this.text;
    }

    public void setText(String[] var1) {
        this.text = var1;
    }
}
