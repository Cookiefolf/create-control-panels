-- ccwatch: prints every console_signal event, with the console it came from.
-- Usage: ccwatch          Ctrl+T stops.
-- Checks: clicking parts on ANY of the joined consoles produces an event, the
-- source console (name or position) is right, and a console standing apart
-- produces nothing.

local console = peripheral.find("control_console")
if not console then error("No control_console found: put the computer against a console", 0) end

-- Also prints console_changed: add, remove or rename a component in the
-- designer ("components", with the console it happened on), and place, break,
-- join, part or rename a console of the group ("consoles", within half a
-- second). Moving or recolouring a component must print nothing.

local function where(source)
  return source.name or ("%d,%d,%d"):format(source.x, source.y, source.z)
end

print("Watching console_signal and console_changed... (Ctrl+T to stop)")
while true do
  local event, side, a, b, source, part = os.pullEvent()
  if event == "console_signal" then
    local named = part and (" '" .. part .. "'") or ""
    print(("[%6.1f] %s: %s #%d%s = %d"):format(os.clock(), side, where(source), a, named, b))
  elseif event == "console_changed" then
    print(("[%6.1f] %s: changed: %s%s"):format(os.clock(), side, a, b and (" on " .. where(b)) or ""))
  end
end
