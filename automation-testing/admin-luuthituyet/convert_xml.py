import re

input_file = "junit_results.xml"
output_file = "junit_results_aio_ready.xml"

with open(input_file, "r", encoding="utf-8") as f:
    content = f.read()

def map_to_aio_key(match):
    old_num = int(match.group(1))
    new_num = old_num + 130
    return f"UN-TC-{new_num}"

updated_content = re.sub(r"UP_TC_(\d+)", map_to_aio_key, content)

with open(output_file, "w", encoding="utf-8") as f:
    f.write(updated_content)

print(f"Đã chuyển đổi thành công! File sẵn sàng upload: {output_file}")
