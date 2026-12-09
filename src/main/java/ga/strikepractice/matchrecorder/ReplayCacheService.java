package ga.strikepractice.matchrecorder;

public interface ReplayCacheService {

    ReplayCacheService.Companion Companion = ReplayCacheService.Companion.INSTANCE;

    void loadCache(CacheInitContext var1);

    final class Companion {

        static final ReplayCacheService.Companion INSTANCE = new ReplayCacheService.Companion();

        private Companion() {}

        public final ReplayCacheService createService() {
            return RecordedMatchesManager.isDatabaseStorage()
                    ? new DatabaseReplayCacheService()
                    : new FileReplayCacheService();
        }
    }
}
