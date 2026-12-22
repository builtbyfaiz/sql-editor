import java.time.LocalDate;
import java.util.List;

public final class SeedData {
    private SeedData() {}

    public static List<Game> games() {
        return List.of(
            game("Minecraft", "2011-11-18",
                "Build, explore and survive in a procedurally generated sandbox world.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/d6/db/8d/d6db8ddf-4c14-6966-97c8-8bca2e3fcb18/AppIcon-0-0-1x_U007emarketing-0-10-0-85-220.png/512x512bb.jpg",
                names("Mojang Studios"), names("Mojang Studios", "Xbox Game Studios"),
                names("Sandbox", "Survival"), names("PC", "PlayStation", "Xbox",
                "Nintendo Switch", "Android", "iOS")),

            game("Garena Free Fire", "2017-12-04",
                "A mobile-focused battle royale game.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/f8/ab/78/f8ab78d0-9fe1-b199-1eb1-876345add998/AppIcon-1795753726-0-0-1x_U007emarketing-0-8-0-85-220.png/512x512bb.jpg",
                names("111dots Studio"), names("Garena"),
                names("Battle Royale", "Shooter"), names("Android", "iOS")),

            game("PUBG: BATTLEGROUNDS", "2017-12-21",
                "A battle royale shooter where players compete to be the last one standing.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/0c/1a/dc/0c1adcc0-b63f-6bdb-3cba-d74161aad06a/AppIcon-0-0-1x_U007emarketing-0-7-0-85-220.png/512x512bb.jpg",
                names("PUBG Studios"), names("Krafton"),
                names("Battle Royale", "Shooter"), names("PC", "PlayStation", "Xbox")),

            game("Grand Theft Auto VI", "2026-11-19",
                "An open-world action-adventure game set in the state of Leonida.",
                "https://www.gtavice.net/content/images/grand-theft-auto-vi-official-cover-art-hi-res.jpg",
                names("Rockstar North"), names("Rockstar Games"),
                names("Action-Adventure", "Open World"),
                names("PlayStation 5", "Xbox Series X|S")),

            game("Clash of Clans", "2012-08-02",
                "Build a village, train troops and battle other players.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/95/97/15/9597153e-4bc3-bee2-c2cc-aff456c387e0/AppIcon-0-0-1x_U007emarketing-0-8-0-85-220.png/512x512bb.jpg",
                names("Supercell"), names("Supercell"),
                names("Strategy", "Base Building"), names("Android", "iOS")),

            game("Candy Crush Saga", "2012-04-12",
                "A match-three puzzle game.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/76/52/76/7652761b-c6e0-26f6-fde5-6e1b05f54929/AppIcon-0-0-1x_U007emarketing-0-8-0-85-220.png/512x512bb.jpg",
                names("King"), names("King"),
                names("Puzzle", "Casual"), names("Android", "iOS", "Web")),

            game("Fruit Ninja", "2010-04-21",
                "Slice fruit with quick swipes while avoiding bombs.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/fb/59/cf/fb59cf00-5a85-a617-fe87-90c3ba231713/AppIcon-0-0-1x_U007emarketing-0-8-0-85-220.png/512x512bb.jpg",
                names("Halfbrick"), names("Halfbrick"),
                names("Arcade", "Casual"), names("Android", "iOS")),

            game("Grand Theft Auto: San Andreas", "2004-10-26",
                "An open-world action-adventure game following Carl Johnson.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple221/v4/c0/02/f2/c002f295-cf73-0278-8e73-d8d1f9e7a9af/AppIcon-0-0-1x_U007emarketing-0-7-0-85-220.png/512x512bb.jpg",
                names("Rockstar North"), names("Rockstar Games"),
                names("Action-Adventure", "Open World"),
                names("PC", "PlayStation 2", "Xbox", "Android", "iOS")),

            game("Roblox", "2006-09-01",
                "An online platform for creating and playing user-generated experiences.",
                "https://is1-ssl.mzstatic.com/image/thumb/Purple211/v4/02/c1/fd/02c1fd54-5fed-f825-0c62-6a5095301157/AppIcon-0-0-1x_U007epad-0-1-0-85-220.png/512x512bb.jpg",
                names("Roblox Corporation"), names("Roblox Corporation"),
                names("Sandbox", "Online"), names("PC", "Xbox", "Android", "iOS")),

            game("Fortnite", "2017-07-21",
                "An online game featuring battle royale and creative modes.",
                "https://upload.wikimedia.org/wikipedia/commons/3/36/Fortnite.png",
                names("Epic Games"), names("Epic Games"),
                names("Battle Royale", "Shooter", "Survival"),
                names("PC", "PlayStation", "Xbox", "Nintendo Switch", "Android"))
        );
    }

    private static Game game(
            String title,
            String releaseDate,
            String description,
            String coverImageUrl,
            List<String> developers,
            List<String> publishers,
            List<String> genres,
            List<String> platforms) {

        return new Game(
            0,
            title,
            LocalDate.parse(releaseDate),
            description,
            null,
            coverImageUrl,
            null,
            "Backlog",
            null,
            developers,
            publishers,
            genres,
            platforms
        );
    }

    private static List<String> names(String... values) {
        return List.of(values);
    }
}
