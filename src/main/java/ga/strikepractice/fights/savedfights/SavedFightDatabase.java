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

    public SavedFightDatabase(StrikePractice plugin) {
        this.plugin = plugin;
    }

    public String[] get(UUID replayId) {
        if (this.exists(replayId)) {
            try {
                Connection connection = this.plugin.mySQL.getConnection();
                String[] parts;
                try {
                    PreparedStatement statement =
                            connection.prepareStatement("SELECT * FROM fights WHERE playback=?");
                    try {
                        statement.setString(1, replayId.toString());
                        ResultSet resultSet = statement.executeQuery();
                        String[] columns = new String[16];
                        if (resultSet.next()) {
                            columns[0] = resultSet.getString("winners");
                            columns[1] = resultSet.getString("losers");
                            columns[2] = resultSet.getString("kit_info");
                            columns[3] = resultSet.getString("arena");
                            columns[4] = resultSet.getString("started");
                            columns[5] = resultSet.getString("ended");
                            columns[6] = resultSet.getString("winners_old_elos");
                            columns[7] = resultSet.getString("losers_old_elos");
                            columns[8] = resultSet.getString("winners_new_elos");
                            columns[9] = resultSet.getString("losers_new_elos");
                            columns[10] = resultSet.getString("inventories");
                            columns[11] = resultSet.getString("hits");
                            columns[12] = resultSet.getString("longest_combo");
                            columns[13] = resultSet.getString("potions_thrown");
                            columns[14] = resultSet.getString("potions_missed");
                            columns[15] = resultSet.getString("potion_accuracy");
                        }
                        resultSet.close();
                        parts = columns;
                    } catch (Throwable failure) {
                        if (statement != null) {
                            try {
                                statement.close();
                            } catch (Throwable throwable) {
                                failure.addSuppressed(throwable);
                            }
                        }
                        throw failure;
                    }
                    if (statement != null) {
                        statement.close();
                    }
                } catch (Throwable failure) {
                    if (connection != null) {
                        try {
                            connection.close();
                        } catch (Throwable throwable) {
                            failure.addSuppressed(throwable);
                        }
                    }
                    throw failure;
                }
                if (connection != null) {
                    connection.close();
                }
                return parts;
            } catch (Exception failure) {
                failure.printStackTrace();
            }
        }
        return null;
    }

    private boolean exists(UUID replayId) {
        try {
            Connection connection = this.plugin.mySQL.getConnection();
            boolean exists;
            label86: {
                try {
                    PreparedStatement statement =
                            connection.prepareStatement("SELECT * FROM fights WHERE playback=?");
                    label79: {
                        try {
                            statement.setString(1, replayId.toString());
                            ResultSet resultSet = statement.executeQuery();
                            if (!resultSet.next()) {
                                break label79;
                            }
                            boolean playback = resultSet.getString("playback") != null;
                            resultSet.close();
                            exists = playback;
                        } catch (Throwable failure) {
                            if (statement != null) {
                                try {
                                    statement.close();
                                } catch (Throwable throwable) {
                                    failure.addSuppressed(throwable);
                                }
                            }
                            throw failure;
                        }
                        if (statement != null) {
                            statement.close();
                        }
                        break label86;
                    }
                    if (statement != null) {
                        statement.close();
                    }
                } catch (Throwable failure) {
                    if (connection != null) {
                        try {
                            connection.close();
                        } catch (Throwable throwable) {
                            failure.addSuppressed(throwable);
                        }
                    }
                    throw failure;
                }
                if (connection != null) {
                    connection.close();
                }
                return false;
            }
            if (connection != null) {
                connection.close();
            }
            return exists;
        } catch (SQLException sqlException) {
            sqlException.printStackTrace();
            return false;
        }
    }
}
