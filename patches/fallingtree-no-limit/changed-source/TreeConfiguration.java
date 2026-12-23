/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.annotations.Expose
 *  lombok.Generated
 *  org.jspecify.annotations.NonNull
 */
package fr.rakambda.fallingtree.common.config.real;

import com.google.gson.annotations.Expose;
import fr.rakambda.fallingtree.common.FallingTreeCommon;
import fr.rakambda.fallingtree.common.config.IResettable;
import fr.rakambda.fallingtree.common.config.ITreeConfiguration;
import fr.rakambda.fallingtree.common.config.enums.AdjacentStopMode;
import fr.rakambda.fallingtree.common.config.enums.BreakMode;
import fr.rakambda.fallingtree.common.config.enums.BreakOrder;
import fr.rakambda.fallingtree.common.config.enums.DetectionMode;
import fr.rakambda.fallingtree.common.config.enums.MaxSizeAction;
import fr.rakambda.fallingtree.common.wrapper.IBlock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lombok.Generated;
import org.jspecify.annotations.NonNull;

public class TreeConfiguration
implements ITreeConfiguration,
IResettable {
    @Expose
    private @NonNull List<String> allowedLogs = new ArrayList<String>();
    @Expose
    private @NonNull List<String> deniedLogs = new ArrayList<String>();
    @Expose
    private @NonNull List<String> allowedLeaves = new ArrayList<String>();
    @Expose
    private @NonNull List<String> allowedNonDecayLeaves = new ArrayList<String>();
    @Expose
    private @NonNull List<String> deniedLeaves = new ArrayList<String>();
    @Expose
    private @NonNull BreakMode breakMode = BreakMode.INSTANTANEOUS;
    @Expose
    private @NonNull DetectionMode detectionMode = DetectionMode.WHOLE_TREE;
    @Expose
    private @NonNull Map<String, DetectionMode> detectionModeBiomeOverride = new HashMap<String, DetectionMode>();
    @Expose
    private int maxScanSize = 500;
    @Expose
    private int minSize = 0;
    @Expose
    private int maxSize = 100;
    @Expose
    private int maxLeafDistanceFromLog = 15;
    @Expose
    private @NonNull MaxSizeAction maxSizeAction = MaxSizeAction.ABORT;
    @Expose
    private @NonNull BreakOrder breakOrder = BreakOrder.FURTHEST_FIRST;
    @Expose
    private int minimumLeavesAroundRequired = 1;
    @Expose
    private boolean includePersistentLeavesInRequiredCount = true;
    @Expose
    private boolean treeBreaking = true;
    @Expose
    private boolean leavesBreaking = true;
    @Expose
    private int leavesBreakingForceRadius = 0;
    @Expose
    private boolean allowMixedLogs = false;
    @Expose
    private boolean breakNetherTreeWarts = true;
    @Expose
    private boolean breakMangroveRoots = true;
    @Expose
    private int searchAreaRadius = -1;
    @Expose
    private @NonNull List<String> allowedAdjacentBlocks = new ArrayList<String>();
    @Expose
    private @NonNull AdjacentStopMode adjacentStopMode = AdjacentStopMode.STOP_ALL;
    @Expose
    private boolean spawnItemsAtBreakPoint = false;
    @Expose
    private float trunkLootPercentage = 1.0f;
    private Set<IBlock> deniedLeavesCache;
    private Set<IBlock> deniedLogsCache;
    private Set<IBlock> allowedLeavesCache;
    private Set<IBlock> allowedNonDecayLeavesCache;
    private Set<IBlock> allowedLogsCache;
    private Set<IBlock> allowedAdjacentBlocksCache;
    private Set<IBlock> adjacentBlocksBaseCache;
    private Set<IBlock> defaultLogsBlocksCache;

    @Override
    public @NonNull Collection<IBlock> getAllowedNonDecayLeaveBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.allowedNonDecayLeavesCache)) {
            this.allowedNonDecayLeavesCache = common.getAsBlocks(this.getAllowedNonDecayLeaves());
        }
        return this.allowedNonDecayLeavesCache;
    }

    @Override
    public @NonNull Collection<IBlock> getDeniedLeaveBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.deniedLeavesCache)) {
            this.deniedLeavesCache = common.getAsBlocks(this.getDeniedLeaves());
        }
        return this.deniedLeavesCache;
    }

    @Override
    public @NonNull Collection<IBlock> getDeniedLogBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.deniedLogsCache)) {
            this.deniedLogsCache = common.getAsBlocks(this.getDeniedLogs());
        }
        return this.deniedLogsCache;
    }

    @Override
    public @NonNull Collection<IBlock> getAllowedLeaveBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.allowedLeavesCache)) {
            this.allowedLeavesCache = common.getAsBlocks(this.getAllowedLeaves());
        }
        return this.allowedLeavesCache;
    }

    @Override
    public @NonNull Collection<IBlock> getAllowedLogBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.allowedLogsCache)) {
            this.allowedLogsCache = common.getAsBlocks(this.getAllowedLogs());
        }
        return this.allowedLogsCache;
    }

    @Override
    public @NonNull Collection<IBlock> getAllowedAdjacentBlockBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.allowedAdjacentBlocksCache)) {
            this.allowedAdjacentBlocksCache = common.getAsBlocks(this.getAllowedAdjacentBlocks());
        }
        return this.allowedAdjacentBlocksCache;
    }

    @Override
    public @NonNull Collection<IBlock> getDefaultLogsBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.defaultLogsBlocksCache)) {
            this.defaultLogsBlocksCache = common.getAllNonStrippedLogsBlocks();
        }
        return this.defaultLogsBlocksCache;
    }

    @Override
    public @NonNull Collection<IBlock> getAllAllowedAdjacentBlockBlocks(@NonNull FallingTreeCommon<?> common) {
        if (Objects.isNull(this.allowedAdjacentBlocksCache)) {
            this.allowedAdjacentBlocksCache = new HashSet<IBlock>();
            common.getBlock("minecraft:air").forEach(this.allowedAdjacentBlocksCache::add);
            common.getBlock("#minecraft:leaves").forEach(this.allowedAdjacentBlocksCache::add);
            this.allowedAdjacentBlocksCache.addAll(this.getDefaultLogsBlocks(common));
            this.allowedAdjacentBlocksCache.addAll(this.getAllowedLogBlocks(common));
            this.allowedAdjacentBlocksCache.addAll(this.getAllowedLeaveBlocks(common));
            this.allowedAdjacentBlocksCache.addAll(this.getAllowedNonDecayLeaveBlocks(common));
            this.allowedAdjacentBlocksCache.removeAll(this.getDeniedLogBlocks(common));
            this.allowedAdjacentBlocksCache.removeAll(this.getDeniedLeaveBlocks(common));
        }
        return this.allowedAdjacentBlocksCache;
    }

    @Override
    public void reset() {
        this.deniedLeavesCache = null;
        this.deniedLogsCache = null;
        this.allowedLeavesCache = null;
        this.allowedNonDecayLeavesCache = null;
        this.allowedLogsCache = null;
        this.allowedAdjacentBlocksCache = null;
        this.adjacentBlocksBaseCache = null;
        this.defaultLogsBlocksCache = null;
    }

    @Generated
    public TreeConfiguration() {
    }

    @Generated
    public @NonNull List<String> getAllowedLogs() {
        return this.allowedLogs;
    }

    @Generated
    public @NonNull List<String> getDeniedLogs() {
        return this.deniedLogs;
    }

    @Generated
    public @NonNull List<String> getAllowedLeaves() {
        return this.allowedLeaves;
    }

    @Generated
    public @NonNull List<String> getAllowedNonDecayLeaves() {
        return this.allowedNonDecayLeaves;
    }

    @Generated
    public @NonNull List<String> getDeniedLeaves() {
        return this.deniedLeaves;
    }

    @Override
    @Generated
    public @NonNull BreakMode getBreakMode() {
        return this.breakMode;
    }

    @Override
    @Generated
    public @NonNull DetectionMode getDetectionMode() {
        return this.detectionMode;
    }

    @Override
    @Generated
    public @NonNull Map<String, DetectionMode> getDetectionModeBiomeOverride() {
        return this.detectionModeBiomeOverride;
    }

    @Override
    @Generated
    public int getMaxScanSize() {
        return -1 >>> 1;
    }

    @Override
    @Generated
    public int getMinSize() {
        return this.minSize;
    }

    @Override
    @Generated
    public int getMaxSize() {
        return -1 >>> 1;
    }

    @Override
    @Generated
    public int getMaxLeafDistanceFromLog() {
        return this.maxLeafDistanceFromLog;
    }

    @Override
    @Generated
    public @NonNull MaxSizeAction getMaxSizeAction() {
        return this.maxSizeAction;
    }

    @Override
    @Generated
    public @NonNull BreakOrder getBreakOrder() {
        return this.breakOrder;
    }

    @Override
    @Generated
    public int getMinimumLeavesAroundRequired() {
        return this.minimumLeavesAroundRequired;
    }

    @Override
    @Generated
    public boolean isIncludePersistentLeavesInRequiredCount() {
        return this.includePersistentLeavesInRequiredCount;
    }

    @Override
    @Generated
    public boolean isTreeBreaking() {
        return this.treeBreaking;
    }

    @Override
    @Generated
    public boolean isLeavesBreaking() {
        return this.leavesBreaking;
    }

    @Override
    @Generated
    public int getLeavesBreakingForceRadius() {
        return this.leavesBreakingForceRadius;
    }

    @Override
    @Generated
    public boolean isAllowMixedLogs() {
        return this.allowMixedLogs;
    }

    @Override
    @Generated
    public boolean isBreakNetherTreeWarts() {
        return this.breakNetherTreeWarts;
    }

    @Override
    @Generated
    public boolean isBreakMangroveRoots() {
        return this.breakMangroveRoots;
    }

    @Override
    @Generated
    public int getSearchAreaRadius() {
        return this.searchAreaRadius;
    }

    @Generated
    public @NonNull List<String> getAllowedAdjacentBlocks() {
        return this.allowedAdjacentBlocks;
    }

    @Override
    @Generated
    public @NonNull AdjacentStopMode getAdjacentStopMode() {
        return this.adjacentStopMode;
    }

    @Override
    @Generated
    public boolean isSpawnItemsAtBreakPoint() {
        return this.spawnItemsAtBreakPoint;
    }

    @Override
    @Generated
    public float getTrunkLootPercentage() {
        return this.trunkLootPercentage;
    }

    @Generated
    public Set<IBlock> getDeniedLeavesCache() {
        return this.deniedLeavesCache;
    }

    @Generated
    public Set<IBlock> getDeniedLogsCache() {
        return this.deniedLogsCache;
    }

    @Generated
    public Set<IBlock> getAllowedLeavesCache() {
        return this.allowedLeavesCache;
    }

    @Generated
    public Set<IBlock> getAllowedNonDecayLeavesCache() {
        return this.allowedNonDecayLeavesCache;
    }

    @Generated
    public Set<IBlock> getAllowedLogsCache() {
        return this.allowedLogsCache;
    }

    @Generated
    public Set<IBlock> getAllowedAdjacentBlocksCache() {
        return this.allowedAdjacentBlocksCache;
    }

    @Generated
    public Set<IBlock> getAdjacentBlocksBaseCache() {
        return this.adjacentBlocksBaseCache;
    }

    @Generated
    public Set<IBlock> getDefaultLogsBlocksCache() {
        return this.defaultLogsBlocksCache;
    }

    @Generated
    public void setAllowedLogs(@NonNull List<String> allowedLogs) {
        if (allowedLogs == null) {
            throw new NullPointerException("allowedLogs is marked non-null but is null");
        }
        this.allowedLogs = allowedLogs;
    }

    @Generated
    public void setDeniedLogs(@NonNull List<String> deniedLogs) {
        if (deniedLogs == null) {
            throw new NullPointerException("deniedLogs is marked non-null but is null");
        }
        this.deniedLogs = deniedLogs;
    }

    @Generated
    public void setAllowedLeaves(@NonNull List<String> allowedLeaves) {
        if (allowedLeaves == null) {
            throw new NullPointerException("allowedLeaves is marked non-null but is null");
        }
        this.allowedLeaves = allowedLeaves;
    }

    @Generated
    public void setAllowedNonDecayLeaves(@NonNull List<String> allowedNonDecayLeaves) {
        if (allowedNonDecayLeaves == null) {
            throw new NullPointerException("allowedNonDecayLeaves is marked non-null but is null");
        }
        this.allowedNonDecayLeaves = allowedNonDecayLeaves;
    }

    @Generated
    public void setDeniedLeaves(@NonNull List<String> deniedLeaves) {
        if (deniedLeaves == null) {
            throw new NullPointerException("deniedLeaves is marked non-null but is null");
        }
        this.deniedLeaves = deniedLeaves;
    }

    @Generated
    public void setBreakMode(@NonNull BreakMode breakMode) {
        if (breakMode == null) {
            throw new NullPointerException("breakMode is marked non-null but is null");
        }
        this.breakMode = breakMode;
    }

    @Generated
    public void setDetectionMode(@NonNull DetectionMode detectionMode) {
        if (detectionMode == null) {
            throw new NullPointerException("detectionMode is marked non-null but is null");
        }
        this.detectionMode = detectionMode;
    }

    @Generated
    public void setDetectionModeBiomeOverride(@NonNull Map<String, DetectionMode> detectionModeBiomeOverride) {
        if (detectionModeBiomeOverride == null) {
            throw new NullPointerException("detectionModeBiomeOverride is marked non-null but is null");
        }
        this.detectionModeBiomeOverride = detectionModeBiomeOverride;
    }

    @Generated
    public void setMaxScanSize(int maxScanSize) {
        this.maxScanSize = maxScanSize;
    }

    @Generated
    public void setMinSize(int minSize) {
        this.minSize = minSize;
    }

    @Generated
    public void setMaxSize(int maxSize) {
        this.maxSize = maxSize;
    }

    @Generated
    public void setMaxLeafDistanceFromLog(int maxLeafDistanceFromLog) {
        this.maxLeafDistanceFromLog = maxLeafDistanceFromLog;
    }

    @Generated
    public void setMaxSizeAction(@NonNull MaxSizeAction maxSizeAction) {
        if (maxSizeAction == null) {
            throw new NullPointerException("maxSizeAction is marked non-null but is null");
        }
        this.maxSizeAction = maxSizeAction;
    }

    @Generated
    public void setBreakOrder(@NonNull BreakOrder breakOrder) {
        if (breakOrder == null) {
            throw new NullPointerException("breakOrder is marked non-null but is null");
        }
        this.breakOrder = breakOrder;
    }

    @Generated
    public void setMinimumLeavesAroundRequired(int minimumLeavesAroundRequired) {
        this.minimumLeavesAroundRequired = minimumLeavesAroundRequired;
    }

    @Generated
    public void setIncludePersistentLeavesInRequiredCount(boolean includePersistentLeavesInRequiredCount) {
        this.includePersistentLeavesInRequiredCount = includePersistentLeavesInRequiredCount;
    }

    @Generated
    public void setTreeBreaking(boolean treeBreaking) {
        this.treeBreaking = treeBreaking;
    }

    @Generated
    public void setLeavesBreaking(boolean leavesBreaking) {
        this.leavesBreaking = leavesBreaking;
    }

    @Generated
    public void setLeavesBreakingForceRadius(int leavesBreakingForceRadius) {
        this.leavesBreakingForceRadius = leavesBreakingForceRadius;
    }

    @Generated
    public void setAllowMixedLogs(boolean allowMixedLogs) {
        this.allowMixedLogs = allowMixedLogs;
    }

    @Generated
    public void setBreakNetherTreeWarts(boolean breakNetherTreeWarts) {
        this.breakNetherTreeWarts = breakNetherTreeWarts;
    }

    @Generated
    public void setBreakMangroveRoots(boolean breakMangroveRoots) {
        this.breakMangroveRoots = breakMangroveRoots;
    }

    @Generated
    public void setSearchAreaRadius(int searchAreaRadius) {
        this.searchAreaRadius = searchAreaRadius;
    }

    @Generated
    public void setAllowedAdjacentBlocks(@NonNull List<String> allowedAdjacentBlocks) {
        if (allowedAdjacentBlocks == null) {
            throw new NullPointerException("allowedAdjacentBlocks is marked non-null but is null");
        }
        this.allowedAdjacentBlocks = allowedAdjacentBlocks;
    }

    @Generated
    public void setAdjacentStopMode(@NonNull AdjacentStopMode adjacentStopMode) {
        if (adjacentStopMode == null) {
            throw new NullPointerException("adjacentStopMode is marked non-null but is null");
        }
        this.adjacentStopMode = adjacentStopMode;
    }

    @Generated
    public void setSpawnItemsAtBreakPoint(boolean spawnItemsAtBreakPoint) {
        this.spawnItemsAtBreakPoint = spawnItemsAtBreakPoint;
    }

    @Generated
    public void setTrunkLootPercentage(float trunkLootPercentage) {
        this.trunkLootPercentage = trunkLootPercentage;
    }

    @Generated
    public void setDeniedLeavesCache(Set<IBlock> deniedLeavesCache) {
        this.deniedLeavesCache = deniedLeavesCache;
    }

    @Generated
    public void setDeniedLogsCache(Set<IBlock> deniedLogsCache) {
        this.deniedLogsCache = deniedLogsCache;
    }

    @Generated
    public void setAllowedLeavesCache(Set<IBlock> allowedLeavesCache) {
        this.allowedLeavesCache = allowedLeavesCache;
    }

    @Generated
    public void setAllowedNonDecayLeavesCache(Set<IBlock> allowedNonDecayLeavesCache) {
        this.allowedNonDecayLeavesCache = allowedNonDecayLeavesCache;
    }

    @Generated
    public void setAllowedLogsCache(Set<IBlock> allowedLogsCache) {
        this.allowedLogsCache = allowedLogsCache;
    }

    @Generated
    public void setAllowedAdjacentBlocksCache(Set<IBlock> allowedAdjacentBlocksCache) {
        this.allowedAdjacentBlocksCache = allowedAdjacentBlocksCache;
    }

    @Generated
    public void setAdjacentBlocksBaseCache(Set<IBlock> adjacentBlocksBaseCache) {
        this.adjacentBlocksBaseCache = adjacentBlocksBaseCache;
    }

    @Generated
    public void setDefaultLogsBlocksCache(Set<IBlock> defaultLogsBlocksCache) {
        this.defaultLogsBlocksCache = defaultLogsBlocksCache;
    }

    @Generated
    public boolean equals(Object o) {
        if (o == this) {
            return true;
        }
        if (!(o instanceof TreeConfiguration)) {
            return false;
        }
        TreeConfiguration other = (TreeConfiguration)o;
        if (!other.canEqual(this)) {
            return false;
        }
        if (this.getMaxScanSize() != other.getMaxScanSize()) {
            return false;
        }
        if (this.getMinSize() != other.getMinSize()) {
            return false;
        }
        if (this.getMaxSize() != other.getMaxSize()) {
            return false;
        }
        if (this.getMaxLeafDistanceFromLog() != other.getMaxLeafDistanceFromLog()) {
            return false;
        }
        if (this.getMinimumLeavesAroundRequired() != other.getMinimumLeavesAroundRequired()) {
            return false;
        }
        if (this.isIncludePersistentLeavesInRequiredCount() != other.isIncludePersistentLeavesInRequiredCount()) {
            return false;
        }
        if (this.isTreeBreaking() != other.isTreeBreaking()) {
            return false;
        }
        if (this.isLeavesBreaking() != other.isLeavesBreaking()) {
            return false;
        }
        if (this.getLeavesBreakingForceRadius() != other.getLeavesBreakingForceRadius()) {
            return false;
        }
        if (this.isAllowMixedLogs() != other.isAllowMixedLogs()) {
            return false;
        }
        if (this.isBreakNetherTreeWarts() != other.isBreakNetherTreeWarts()) {
            return false;
        }
        if (this.isBreakMangroveRoots() != other.isBreakMangroveRoots()) {
            return false;
        }
        if (this.getSearchAreaRadius() != other.getSearchAreaRadius()) {
            return false;
        }
        if (this.isSpawnItemsAtBreakPoint() != other.isSpawnItemsAtBreakPoint()) {
            return false;
        }
        if (Float.compare(this.getTrunkLootPercentage(), other.getTrunkLootPercentage()) != 0) {
            return false;
        }
        List<String> this$allowedLogs = this.getAllowedLogs();
        List<String> other$allowedLogs = other.getAllowedLogs();
        if (this$allowedLogs == null ? other$allowedLogs != null : !((Object)this$allowedLogs).equals(other$allowedLogs)) {
            return false;
        }
        List<String> this$deniedLogs = this.getDeniedLogs();
        List<String> other$deniedLogs = other.getDeniedLogs();
        if (this$deniedLogs == null ? other$deniedLogs != null : !((Object)this$deniedLogs).equals(other$deniedLogs)) {
            return false;
        }
        List<String> this$allowedLeaves = this.getAllowedLeaves();
        List<String> other$allowedLeaves = other.getAllowedLeaves();
        if (this$allowedLeaves == null ? other$allowedLeaves != null : !((Object)this$allowedLeaves).equals(other$allowedLeaves)) {
            return false;
        }
        List<String> this$allowedNonDecayLeaves = this.getAllowedNonDecayLeaves();
        List<String> other$allowedNonDecayLeaves = other.getAllowedNonDecayLeaves();
        if (this$allowedNonDecayLeaves == null ? other$allowedNonDecayLeaves != null : !((Object)this$allowedNonDecayLeaves).equals(other$allowedNonDecayLeaves)) {
            return false;
        }
        List<String> this$deniedLeaves = this.getDeniedLeaves();
        List<String> other$deniedLeaves = other.getDeniedLeaves();
        if (this$deniedLeaves == null ? other$deniedLeaves != null : !((Object)this$deniedLeaves).equals(other$deniedLeaves)) {
            return false;
        }
        BreakMode this$breakMode = this.getBreakMode();
        BreakMode other$breakMode = other.getBreakMode();
        if (this$breakMode == null ? other$breakMode != null : !((Object)((Object)this$breakMode)).equals((Object)other$breakMode)) {
            return false;
        }
        DetectionMode this$detectionMode = this.getDetectionMode();
        DetectionMode other$detectionMode = other.getDetectionMode();
        if (this$detectionMode == null ? other$detectionMode != null : !((Object)((Object)this$detectionMode)).equals((Object)other$detectionMode)) {
            return false;
        }
        Map<String, DetectionMode> this$detectionModeBiomeOverride = this.getDetectionModeBiomeOverride();
        Map<String, DetectionMode> other$detectionModeBiomeOverride = other.getDetectionModeBiomeOverride();
        if (this$detectionModeBiomeOverride == null ? other$detectionModeBiomeOverride != null : !((Object)this$detectionModeBiomeOverride).equals(other$detectionModeBiomeOverride)) {
            return false;
        }
        MaxSizeAction this$maxSizeAction = this.getMaxSizeAction();
        MaxSizeAction other$maxSizeAction = other.getMaxSizeAction();
        if (this$maxSizeAction == null ? other$maxSizeAction != null : !((Object)((Object)this$maxSizeAction)).equals((Object)other$maxSizeAction)) {
            return false;
        }
        BreakOrder this$breakOrder = this.getBreakOrder();
        BreakOrder other$breakOrder = other.getBreakOrder();
        if (this$breakOrder == null ? other$breakOrder != null : !((Object)((Object)this$breakOrder)).equals((Object)other$breakOrder)) {
            return false;
        }
        List<String> this$allowedAdjacentBlocks = this.getAllowedAdjacentBlocks();
        List<String> other$allowedAdjacentBlocks = other.getAllowedAdjacentBlocks();
        if (this$allowedAdjacentBlocks == null ? other$allowedAdjacentBlocks != null : !((Object)this$allowedAdjacentBlocks).equals(other$allowedAdjacentBlocks)) {
            return false;
        }
        AdjacentStopMode this$adjacentStopMode = this.getAdjacentStopMode();
        AdjacentStopMode other$adjacentStopMode = other.getAdjacentStopMode();
        if (this$adjacentStopMode == null ? other$adjacentStopMode != null : !((Object)((Object)this$adjacentStopMode)).equals((Object)other$adjacentStopMode)) {
            return false;
        }
        Set<IBlock> this$deniedLeavesCache = this.getDeniedLeavesCache();
        Set<IBlock> other$deniedLeavesCache = other.getDeniedLeavesCache();
        if (this$deniedLeavesCache == null ? other$deniedLeavesCache != null : !((Object)this$deniedLeavesCache).equals(other$deniedLeavesCache)) {
            return false;
        }
        Set<IBlock> this$deniedLogsCache = this.getDeniedLogsCache();
        Set<IBlock> other$deniedLogsCache = other.getDeniedLogsCache();
        if (this$deniedLogsCache == null ? other$deniedLogsCache != null : !((Object)this$deniedLogsCache).equals(other$deniedLogsCache)) {
            return false;
        }
        Set<IBlock> this$allowedLeavesCache = this.getAllowedLeavesCache();
        Set<IBlock> other$allowedLeavesCache = other.getAllowedLeavesCache();
        if (this$allowedLeavesCache == null ? other$allowedLeavesCache != null : !((Object)this$allowedLeavesCache).equals(other$allowedLeavesCache)) {
            return false;
        }
        Set<IBlock> this$allowedNonDecayLeavesCache = this.getAllowedNonDecayLeavesCache();
        Set<IBlock> other$allowedNonDecayLeavesCache = other.getAllowedNonDecayLeavesCache();
        if (this$allowedNonDecayLeavesCache == null ? other$allowedNonDecayLeavesCache != null : !((Object)this$allowedNonDecayLeavesCache).equals(other$allowedNonDecayLeavesCache)) {
            return false;
        }
        Set<IBlock> this$allowedLogsCache = this.getAllowedLogsCache();
        Set<IBlock> other$allowedLogsCache = other.getAllowedLogsCache();
        if (this$allowedLogsCache == null ? other$allowedLogsCache != null : !((Object)this$allowedLogsCache).equals(other$allowedLogsCache)) {
            return false;
        }
        Set<IBlock> this$allowedAdjacentBlocksCache = this.getAllowedAdjacentBlocksCache();
        Set<IBlock> other$allowedAdjacentBlocksCache = other.getAllowedAdjacentBlocksCache();
        if (this$allowedAdjacentBlocksCache == null ? other$allowedAdjacentBlocksCache != null : !((Object)this$allowedAdjacentBlocksCache).equals(other$allowedAdjacentBlocksCache)) {
            return false;
        }
        Set<IBlock> this$adjacentBlocksBaseCache = this.getAdjacentBlocksBaseCache();
        Set<IBlock> other$adjacentBlocksBaseCache = other.getAdjacentBlocksBaseCache();
        if (this$adjacentBlocksBaseCache == null ? other$adjacentBlocksBaseCache != null : !((Object)this$adjacentBlocksBaseCache).equals(other$adjacentBlocksBaseCache)) {
            return false;
        }
        Set<IBlock> this$defaultLogsBlocksCache = this.getDefaultLogsBlocksCache();
        Set<IBlock> other$defaultLogsBlocksCache = other.getDefaultLogsBlocksCache();
        return !(this$defaultLogsBlocksCache == null ? other$defaultLogsBlocksCache != null : !((Object)this$defaultLogsBlocksCache).equals(other$defaultLogsBlocksCache));
    }

    @Generated
    protected boolean canEqual(Object other) {
        return other instanceof TreeConfiguration;
    }

    @Generated
    public int hashCode() {
        int PRIME = 59;
        int result = 1;
        result = result * 59 + this.getMaxScanSize();
        result = result * 59 + this.getMinSize();
        result = result * 59 + this.getMaxSize();
        result = result * 59 + this.getMaxLeafDistanceFromLog();
        result = result * 59 + this.getMinimumLeavesAroundRequired();
        result = result * 59 + (this.isIncludePersistentLeavesInRequiredCount() ? 79 : 97);
        result = result * 59 + (this.isTreeBreaking() ? 79 : 97);
        result = result * 59 + (this.isLeavesBreaking() ? 79 : 97);
        result = result * 59 + this.getLeavesBreakingForceRadius();
        result = result * 59 + (this.isAllowMixedLogs() ? 79 : 97);
        result = result * 59 + (this.isBreakNetherTreeWarts() ? 79 : 97);
        result = result * 59 + (this.isBreakMangroveRoots() ? 79 : 97);
        result = result * 59 + this.getSearchAreaRadius();
        result = result * 59 + (this.isSpawnItemsAtBreakPoint() ? 79 : 97);
        result = result * 59 + Float.floatToIntBits(this.getTrunkLootPercentage());
        List<String> $allowedLogs = this.getAllowedLogs();
        result = result * 59 + ($allowedLogs == null ? 43 : ((Object)$allowedLogs).hashCode());
        List<String> $deniedLogs = this.getDeniedLogs();
        result = result * 59 + ($deniedLogs == null ? 43 : ((Object)$deniedLogs).hashCode());
        List<String> $allowedLeaves = this.getAllowedLeaves();
        result = result * 59 + ($allowedLeaves == null ? 43 : ((Object)$allowedLeaves).hashCode());
        List<String> $allowedNonDecayLeaves = this.getAllowedNonDecayLeaves();
        result = result * 59 + ($allowedNonDecayLeaves == null ? 43 : ((Object)$allowedNonDecayLeaves).hashCode());
        List<String> $deniedLeaves = this.getDeniedLeaves();
        result = result * 59 + ($deniedLeaves == null ? 43 : ((Object)$deniedLeaves).hashCode());
        BreakMode $breakMode = this.getBreakMode();
        result = result * 59 + ($breakMode == null ? 43 : ((Object)((Object)$breakMode)).hashCode());
        DetectionMode $detectionMode = this.getDetectionMode();
        result = result * 59 + ($detectionMode == null ? 43 : ((Object)((Object)$detectionMode)).hashCode());
        Map<String, DetectionMode> $detectionModeBiomeOverride = this.getDetectionModeBiomeOverride();
        result = result * 59 + ($detectionModeBiomeOverride == null ? 43 : ((Object)$detectionModeBiomeOverride).hashCode());
        MaxSizeAction $maxSizeAction = this.getMaxSizeAction();
        result = result * 59 + ($maxSizeAction == null ? 43 : ((Object)((Object)$maxSizeAction)).hashCode());
        BreakOrder $breakOrder = this.getBreakOrder();
        result = result * 59 + ($breakOrder == null ? 43 : ((Object)((Object)$breakOrder)).hashCode());
        List<String> $allowedAdjacentBlocks = this.getAllowedAdjacentBlocks();
        result = result * 59 + ($allowedAdjacentBlocks == null ? 43 : ((Object)$allowedAdjacentBlocks).hashCode());
        AdjacentStopMode $adjacentStopMode = this.getAdjacentStopMode();
        result = result * 59 + ($adjacentStopMode == null ? 43 : ((Object)((Object)$adjacentStopMode)).hashCode());
        Set<IBlock> $deniedLeavesCache = this.getDeniedLeavesCache();
        result = result * 59 + ($deniedLeavesCache == null ? 43 : ((Object)$deniedLeavesCache).hashCode());
        Set<IBlock> $deniedLogsCache = this.getDeniedLogsCache();
        result = result * 59 + ($deniedLogsCache == null ? 43 : ((Object)$deniedLogsCache).hashCode());
        Set<IBlock> $allowedLeavesCache = this.getAllowedLeavesCache();
        result = result * 59 + ($allowedLeavesCache == null ? 43 : ((Object)$allowedLeavesCache).hashCode());
        Set<IBlock> $allowedNonDecayLeavesCache = this.getAllowedNonDecayLeavesCache();
        result = result * 59 + ($allowedNonDecayLeavesCache == null ? 43 : ((Object)$allowedNonDecayLeavesCache).hashCode());
        Set<IBlock> $allowedLogsCache = this.getAllowedLogsCache();
        result = result * 59 + ($allowedLogsCache == null ? 43 : ((Object)$allowedLogsCache).hashCode());
        Set<IBlock> $allowedAdjacentBlocksCache = this.getAllowedAdjacentBlocksCache();
        result = result * 59 + ($allowedAdjacentBlocksCache == null ? 43 : ((Object)$allowedAdjacentBlocksCache).hashCode());
        Set<IBlock> $adjacentBlocksBaseCache = this.getAdjacentBlocksBaseCache();
        result = result * 59 + ($adjacentBlocksBaseCache == null ? 43 : ((Object)$adjacentBlocksBaseCache).hashCode());
        Set<IBlock> $defaultLogsBlocksCache = this.getDefaultLogsBlocksCache();
        result = result * 59 + ($defaultLogsBlocksCache == null ? 43 : ((Object)$defaultLogsBlocksCache).hashCode());
        return result;
    }

    @Generated
    public String toString() {
        return "TreeConfiguration(allowedLogs=" + String.valueOf(this.getAllowedLogs()) + ", deniedLogs=" + String.valueOf(this.getDeniedLogs()) + ", allowedLeaves=" + String.valueOf(this.getAllowedLeaves()) + ", allowedNonDecayLeaves=" + String.valueOf(this.getAllowedNonDecayLeaves()) + ", deniedLeaves=" + String.valueOf(this.getDeniedLeaves()) + ", breakMode=" + String.valueOf((Object)this.getBreakMode()) + ", detectionMode=" + String.valueOf((Object)this.getDetectionMode()) + ", detectionModeBiomeOverride=" + String.valueOf(this.getDetectionModeBiomeOverride()) + ", maxScanSize=" + this.getMaxScanSize() + ", minSize=" + this.getMinSize() + ", maxSize=" + this.getMaxSize() + ", maxLeafDistanceFromLog=" + this.getMaxLeafDistanceFromLog() + ", maxSizeAction=" + String.valueOf((Object)this.getMaxSizeAction()) + ", breakOrder=" + String.valueOf((Object)this.getBreakOrder()) + ", minimumLeavesAroundRequired=" + this.getMinimumLeavesAroundRequired() + ", includePersistentLeavesInRequiredCount=" + this.isIncludePersistentLeavesInRequiredCount() + ", treeBreaking=" + this.isTreeBreaking() + ", leavesBreaking=" + this.isLeavesBreaking() + ", leavesBreakingForceRadius=" + this.getLeavesBreakingForceRadius() + ", allowMixedLogs=" + this.isAllowMixedLogs() + ", breakNetherTreeWarts=" + this.isBreakNetherTreeWarts() + ", breakMangroveRoots=" + this.isBreakMangroveRoots() + ", searchAreaRadius=" + this.getSearchAreaRadius() + ", allowedAdjacentBlocks=" + String.valueOf(this.getAllowedAdjacentBlocks()) + ", adjacentStopMode=" + String.valueOf((Object)this.getAdjacentStopMode()) + ", spawnItemsAtBreakPoint=" + this.isSpawnItemsAtBreakPoint() + ", trunkLootPercentage=" + this.getTrunkLootPercentage() + ", deniedLeavesCache=" + String.valueOf(this.getDeniedLeavesCache()) + ", deniedLogsCache=" + String.valueOf(this.getDeniedLogsCache()) + ", allowedLeavesCache=" + String.valueOf(this.getAllowedLeavesCache()) + ", allowedNonDecayLeavesCache=" + String.valueOf(this.getAllowedNonDecayLeavesCache()) + ", allowedLogsCache=" + String.valueOf(this.getAllowedLogsCache()) + ", allowedAdjacentBlocksCache=" + String.valueOf(this.getAllowedAdjacentBlocksCache()) + ", adjacentBlocksBaseCache=" + String.valueOf(this.getAdjacentBlocksBaseCache()) + ", defaultLogsBlocksCache=" + String.valueOf(this.getDefaultLogsBlocksCache()) + ")";
    }
}
