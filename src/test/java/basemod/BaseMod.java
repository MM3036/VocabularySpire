package basemod;
import basemod.interfaces.ISubscriber;
import basemod.abstracts.CustomSavableRaw;
import basemod.helpers.RelicType;
import com.megacrit.cardcrawl.relics.AbstractRelic;
import java.util.*;
import basemod.abstracts.CustomReward;
import com.megacrit.cardcrawl.rewards.RewardItem;
import com.megacrit.cardcrawl.rewards.RewardSave;
/** Subscription sink fixture; real interfaces come from Amethyst's BaseMod.jar. */
public final class BaseMod {
    public static ISubscriber subscriber;
    public static void subscribe(ISubscriber value) { subscriber = value; }
    public static final Map<String, CustomSavableRaw> saveFields = new HashMap<String, CustomSavableRaw>();
    public static final Map<String, AbstractRelic> relics = new HashMap<String, AbstractRelic>();
    public static String relicStrings;
    public static void addSaveField(String key, CustomSavableRaw field) { saveFields.put(key, field); }
    public static void loadCustomStrings(Class<?> type, String json) { relicStrings = json; }
    public static void addRelic(AbstractRelic relic, RelicType type) { relics.put(relic.relicId, relic); }
    public interface LoadCustomReward { CustomReward onLoad(RewardSave reward); }
    public interface SaveCustomReward { RewardSave onSave(CustomReward reward); }
    public static final Map<RewardItem.RewardType, LoadCustomReward> rewardLoads = new HashMap<RewardItem.RewardType, LoadCustomReward>();
    public static final Map<RewardItem.RewardType, SaveCustomReward> rewardSaves = new HashMap<RewardItem.RewardType, SaveCustomReward>();
    public static void registerCustomReward(RewardItem.RewardType type, LoadCustomReward load, SaveCustomReward save) {
        rewardLoads.put(type, load); rewardSaves.put(type, save);
    }
    public static boolean customRewardTypeExists(RewardItem.RewardType type) { return rewardSaves.containsKey(type); }
    public static final Map<String,basemod.eventUtil.AddEventParams> events=new HashMap<String,basemod.eventUtil.AddEventParams>();
    public static void addEvent(basemod.eventUtil.AddEventParams params){events.put(params.eventID,params);}
}
