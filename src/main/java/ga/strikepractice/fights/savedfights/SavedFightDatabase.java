package ga.strikepractice.fights.savedfights;

import ga.strikepractice.StrikePractice;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public class SavedFightDatabase {
    @Deprecated public static final String COL_ARENA = "arena";
    @Deprecated public static final String COL_STARTED = "started";
    @Deprecated public static final String COL_ENDED = "ended";
    @Deprecated public static final String COL_WINNERS = "winners";
    @Deprecated public static final String COL_LOSERS = "losers";
    @Deprecated public static final String COL_KIT_INFO = "kit_info";
    @Deprecated public static final String COL_LOSERS_OLD_ELOS = "losers_old_elos";
    @Deprecated public static final String COL_WINNERS_OLD_ELOS = "winners_old_elos";
    @Deprecated public static final String COL_LOSERS_NEW_ELOS = "losers_new_elos";
    @Deprecated public static final String COL_WINNERS_NEW_ELOS = "winners_new_elos";
    @Deprecated public static final String COL_INVENTORIES = "inventories";
    @Deprecated public static final String COL_HITS = "hits";
    @Deprecated public static final String COL_LONGEST_COMBO = "longest_combo";
    @Deprecated public static final String COL_POTIONS_THROWN = "potions_thrown";
    @Deprecated public static final String COL_POTIONS_MISSED = "potions_missed";
    @Deprecated public static final String COL_POTION_ACCURACY = "potion_accuracy";
    private final StrikePractice plugin;

    public SavedFightDatabase(StrikePractice var1) {
        this.plugin = var1;
    }

    public String[] get(UUID var1) {
        if (this.exists(var1)) {
            try {
                Connection var2 = this.plugin.mySQL.getConnection();
                String[] var6;
                try {
                    PreparedStatement var3 =
                            var2.prepareStatement("SELECT * FROM fights WHERE playback=?");
                    try {
                        var3.setString(1, var1.toString());
                        ResultSet var4 = var3.executeQuery();
                        String[] var5 = new String[16];
                        if (var4.next()) {
                            var5[0] = var4.getString("winners");
                            var5[1] = var4.getString("losers");
                            var5[2] = var4.getString("kit_info");
                            var5[3] = var4.getString("arena");
                            var5[4] = var4.getString("started");
                            var5[5] = var4.getString("ended");
                            var5[6] = var4.getString("winners_old_elos");
                            var5[7] = var4.getString("losers_old_elos");
                            var5[8] = var4.getString("winners_new_elos");
                            var5[9] = var4.getString("losers_new_elos");
                            var5[10] = var4.getString("inventories");
                            var5[11] = var4.getString("hits");
                            var5[12] = var4.getString("longest_combo");
                            var5[13] = var4.getString("potions_thrown");
                            var5[14] = var4.getString("potions_missed");
                            var5[15] = var4.getString("potion_accuracy");
                        }
                        var4.close();
                        var6 = var5;
                    } catch (Throwable var9) {
                        if (var3 != null) {
                            try {
                                var3.close();
                            } catch (Throwable var8) {
                                var9.addSuppressed(var8);
                            }
                        }
                        throw var9;
                    }
                    if (var3 != null) {
                        var3.close();
                    }
                } catch (Throwable var10) {
                    if (var2 != null) {
                        try {
                            var2.close();
                        } catch (Throwable var7) {
                            var10.addSuppressed(var7);
                        }
                    }
                    throw var10;
                }
                if (var2 != null) {
                    var2.close();
                }
                return var6;
            } catch (Exception var11) {
                var11.printStackTrace();
            }
        }
        return null;
    }

    private boolean exists(UUID var1) {
        try {
            Connection var2 = this.plugin.mySQL.getConnection();
            boolean var6;
            label86:
            {
                try {
                    PreparedStatement var3 =
                            var2.prepareStatement("SELECT * FROM fights WHERE playback=?");
                    label79:
                    {
                        try {
                            var3.setString(1, var1.toString());
                            ResultSet var4 = var3.executeQuery();
                            if (!var4.next()) {
                                break label79;
                            }
                            boolean var5 = var4.getString("playback") != null;
                            var4.close();
                            var6 = var5;
                        } catch (Throwable var9) {
                            if (var3 != null) {
                                try {
                                    var3.close();
                                } catch (Throwable var8) {
                                    var9.addSuppressed(var8);
                                }
                            }
                            throw var9;
                        }
                        if (var3 != null) {
                            var3.close();
                        }
                        break label86;
                    }
                    if (var3 != null) {
                        var3.close();
                    }
                } catch (Throwable var10) {
                    if (var2 != null) {
                        try {
                            var2.close();
                        } catch (Throwable var7) {
                            var10.addSuppressed(var7);
                        }
                    }
                    throw var10;
                }
                if (var2 != null) {
                    var2.close();
                }
                return false;
            }
            if (var2 != null) {
                var2.close();
            }
            return var6;
        } catch (SQLException var11) {
            var11.printStackTrace();
            return false;
        }
    }
}
