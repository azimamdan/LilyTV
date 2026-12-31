# PROTOTYPE. The remote test in Chrome, two parts at the same time (this computer has two cores)
d="$(cd "$(dirname "$0")" && pwd)"; t=$(mktemp -d)
for i in 1 2; do
  timeout 55 google-chrome --headless=new --no-sandbox --disable-gpu --user-data-dir=$t/$i --window-size=1920,1080 --virtual-time-budget=5000 --dump-dom "file://$d/out/screens.html#bare=1&test=$i&of=2" 2>/dev/null | grep -A60 '<pre>RESULT part\|<pre>RESULT ERROR' | grep -v 'document.body' > $t/r$i || echo "part $i: no result" > $t/r$i &
done; wait; cat $t/r1 $t/r2; rm -r $t
