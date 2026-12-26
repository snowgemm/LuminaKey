---
name: humanize-copy
description: Rewrite Vietnamese and English copy (UI strings, README, website, and AI rewrite prompts) so it reads like a real person wrote it, removing AI writing tells while keeping exact facts and docs/spec/copy.md rules.
---
1. **Strip AI tells:** Remove stiff transitions ("hơn nữa", "ngoài ra", "không chỉ... mà còn...", "moreover", "furthermore", "delve") and hollow hype ("mạnh mẽ", "liền mạch", "đột phá", "tối ưu hóa trải nghiệm", "seamless", "elevate", "unleash", "next-gen").
2. **Respect `docs/spec/copy.md`:** Never introduce banned UI words checked by `InterfaceTextTest` ("Liquid Glass", "kính lỏng", "siêu", "cực", "tuyệt đối", "thông minh", "chuyên sâu", "Pro", "hệ sinh thái", "1 chạm", "trải nghiệm", "tối ưu", ` & `, `•`, `·`, `✨`).
3. **Vary rhythm and stay concrete:** Mix short and medium sentences. State what the feature actually does in plain words ("tách khóa AI khỏi sao lưu Google") instead of abstract praise.
4. **Preserve every fact:** Never alter numbers, versions, file paths, command syntax, or technical accuracy while humanizing phrasing.
