content = open(
    r"app/src/main/java/com/etang/mt_launcher/launcher/MainActivity.java",
    encoding="utf-8",
).read()
lines = content.split("\n")

# Find WeatherHandler start
start_line = None
for i, l in enumerate(lines):
    if "private static class WeatherHandler" in l:
        start_line = i + 1
        break
print("WeatherHandler starts at line", start_line)

# Trace braces
depth = 0
started = False
end_line = None
for i in range(start_line - 1, len(lines)):
    for ch in lines[i]:
        if ch == "{":
            depth += 1
            started = True
        elif ch == "}":
            depth -= 1
            if started and depth == 0:
                end_line = i + 1
                break
    if end_line:
        break

print("WeatherHandler ends at line", end_line)
print("Lines around end:")
for j in range(end_line - 3, end_line + 4):
    print(f"  L{j+1}: {lines[j]}")

# Check onClick
onclick_line = None
for i, l in enumerate(lines):
    if "public void onClick(View v)" in l:
        onclick_line = i + 1
        break
print("onClick at line", onclick_line)
print(
    "onClick is", "INSIDE" if end_line > onclick_line else "OUTSIDE", "WeatherHandler"
)
