package world;

import rendering.Renderer;
import rendering.SpriteManager;

import java.util.ArrayList;
import java.util.List;

/**
 * 8-Stage Eldoria & Inner Citadel Progression (40 Rooms Total):
 * 0. Stage 0 - Royal Training Grounds (Tutorial: 0-1)
 * 1. Stage 1 - The Shattered Outskirts (1-1..1-5 Boss: Belial + Post-Stage NPC)
 * 2. Stage 2 - The Weeping Woods (2-1..2-5)
 * 3. Stage 3 - Oakhaven in Ashes (3-1..3-5; 3-3 Merchant Outpost; 3-5 Boss: Malakor + Post-Stage NPC)
 * 4. Stage 4 - The Sunken Threshold (4-1..4-5; Post-Stage NPC at 4-5)
 * 5. Stage 5 - The Brass Foundry (5-1..5-5; 5-3 Merchant Outpost; Pipes & Steam Vents; 5-5 Boss: Vulkar + NPC)
 * 6. Stage 6 - The Scalding Cisterns (6-1..6-5; Boiling Water DoT; 6-5 Boss: Thalassor + NPC)
 * 7. Stage 7 - The Sunlit Courtyard (7-1..7-5; 7-3 Merchant Outpost; 7-5 Boss: Aurelius + Live Grand Door Cutscene + NPC)
 * 8. Stage 8 - The Inner Citadel (Strictly 3 Combat Rooms: 8-1 Entrance, 8-2 Library, 8-3 Dining Hall & Corridor + 8-4 Throne Room Final Boss)
 */
public final class Dungeon {
    public static final int TOTAL_STAGES = 8;
    public static final int ROOMS_PER_STAGE = 5;

    private final List<Room> rooms = new ArrayList<>();
    private final boolean[] visited;
    private int currentRoomIndex;

    public Dungeon(SpriteManager sprites, Renderer renderer) {
        this(sprites, renderer, 1);
    }

    public Dungeon(SpriteManager sprites, Renderer renderer, int ignoredTier) {
        int rows = 17;
        Room.Type[] stageTypes = {
                Room.Type.STAGE_1_OUTSKIRTS,
                Room.Type.STAGE_2_WEEPING_WOODS,
                Room.Type.STAGE_3_OAKHAVEN,
                Room.Type.STAGE_4_SUNKEN_THRESHOLD,
                Room.Type.STAGE_5_BRASS_FOUNDRY,
                Room.Type.STAGE_6_SCALDING_CISTERNS,
                Room.Type.STAGE_7_SUNLIT_COURTYARD,
                Room.Type.STAGE_8_INNER_CITADEL
        };
        String[] stageNames = {
                "Stage 1 - The Shattered Outskirts",
                "Stage 2 - The Weeping Woods",
                "Stage 3 - Oakhaven in Ashes",
                "Stage 4 - The Sunken Threshold",
                "Stage 5 - The Brass Foundry",
                "Stage 6 - The Scalding Cisterns",
                "Stage 7 - The Sunlit Courtyard",
                "Stage 8 - The Inner Citadel"
        };
        String[] biomes = {
                "shattered_outskirts",
                "weeping_woods",
                "oakhaven_ashes",
                "sunken_threshold",
                "brass_foundry",
                "scalding_cisterns",
                "sunlit_courtyard",
                "inner_citadel"
        };

        int idx = 0;
        // Stage 0: Royal Training Grounds (Tutorial Stage)
        rooms.add(new Room(idx++, 0, 1, Room.Type.STAGE_0_TUTORIAL, "Stage 0 - Royal Training Grounds",
                sprites, renderer, 72, rows, 1, "shattered_outskirts"));

        for (int s = 0; s < TOTAL_STAGES; s++) {
            int stageNum = s + 1;
            int tier = (stageNum >= 4) ? ((stageNum >= 7) ? 3 : 2) : 1;
            int roomCount = (stageNum == 8) ? 4 : ROOMS_PER_STAGE; // Stage 8 has 3 combat rooms + 8-4 Throne Room
            for (int r = 0; r < roomCount; r++) {
                int roomNum = r + 1;
                int roomRows = (stageNum == 8 && roomNum == 2) ? 20 : rows; // 8-2 Library verticality
                int cols;
                if ((stageNum == 3 && roomNum == 3)
                        || (stageNum == 5 && roomNum == 3)
                        || (stageNum == 7 && roomNum == 3)) {
                    cols = 46; // Designated Floor-Restricted Merchant Outposts
                } else if (stageNum == 8 && roomNum == 3) {
                    cols = 66; // Banquet Hall + Long Atmospheric Corridor
                } else if ((stageNum == 5 && roomNum == 5)
                        || (stageNum == 6 && roomNum == 5)
                        || (stageNum == 7 && roomNum == 5)
                        || (stageNum == 8 && roomNum == 4)) {
                    cols = 58; // Major / Final Boss Arenas & Central Grand Castle Door Courtyard
                } else if (stageNum == 1 && roomNum == 5 || stageNum == 3 && roomNum == 5) {
                    cols = 54;
                } else {
                    cols = 46 + ((s + r) % 3) * 4;
                }

                String fullTitle;
                if (stageNum == 8) {
                    String[] s8Names = {
                            "Stage 8 - The Grand Entrance Hall (8-1)",
                            "Stage 8 - The Royal Library & Study (8-2)",
                            "Stage 8 - Grand Dining Hall & Corridor (8-3)",
                            "Stage 8 - The Royal Throne Room (8-4)"
                    };
                    fullTitle = s8Names[r];
                } else {
                    fullTitle = stageNames[s] + " (" + stageNum + "-" + roomNum + ")";
                }

                rooms.add(new Room(idx++, stageNum, roomNum, stageTypes[s], fullTitle,
                        sprites, renderer, cols, roomRows, tier, biomes[s]));
            }
        }

        visited = new boolean[rooms.size()];
        currentRoomIndex = 0;
        visited[0] = true;
    }

    public int getStageStartIndex(int stageNum) {
        if (stageNum <= 0) return 0;
        for (int i = 0; i < rooms.size(); i++) {
            if (rooms.get(i).getStageNumber() == stageNum) return i;
        }
        return rooms.size() - 1;
    }

    public Room getCurrentRoom() {
        return rooms.get(currentRoomIndex);
    }

    public void moveToRoom(int nextIndex) {
        if (nextIndex >= 0 && nextIndex < rooms.size()) {
            currentRoomIndex = nextIndex;
            visited[currentRoomIndex] = true;
        }
    }

    public int getTier() { return getCurrentRoom().getTier(); }
    public int getCurrentStageNumber() { return getCurrentRoom().getStageNumber(); }
    public int getCurrentRoomInStage() { return getCurrentRoom().getRoomNumber(); }
    public String getFloorTitle() { return getCurrentRoom().getTitle(); }
    public int getCurrentRoomIndex() { return currentRoomIndex; }
    public int getRoomCount() { return rooms.size(); }
    public boolean isVisited(int index) { return visited[index]; }
    public Room getRoom(int index) { return rooms.get(index); }
}
