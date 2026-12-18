# Патчер Let's Do → Minecraft 26.3

Собирает Let's Do (Vinery, Bakery, Farm & Charm, Foundation) под 26.3 из официальных jar 1.21.1 с Modrinth.
Мод-файлов в патчере нет — только бинарная разница до нашей сборки под 26.3 (как paperclip у Paper).

- Перед работой сверяет SHA-1 официальных jar, после — SHA-256 содержимого результата с эталоном.
- `build.sh` собирает патчер, но ему нужны наши jar 26.3 (`../jars`) и официальные (`../upstream-jars`) — их в репо нет.

Код патчера — все права защищены (`LICENSE`). Сами моды Let's Do принадлежат Satisfy.

Copyright (c) 2026 silentaloud · все права защищены ([LICENSE](LICENSE))
