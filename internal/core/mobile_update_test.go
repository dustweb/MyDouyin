package core

import (
	"fmt"
	"net/http"
	"net/http/httptest"
	"strings"
	"testing"
)

func TestMobileUpdateVersionAndAsset(t *testing.T) {
	latest, asset := latestMobileAsset(map[string]string{
		"mydouyin-mobile-0.2.99.9-arm64-v8a.apk": "a",
		"mydouyin-mobile-0.2.100.10-arm64-v8a.apk": "b",
		"mydouyin-mobile-0.2.100.11-arm64-v8a-debug.apk": "c",
		"mydouyin-tv-9.9.9-arm64-v8a.apk": "d",
		"mydouyin-mobile-0.2.100.12-arm64-v8a.apk": "e",
	})
	if latest != "0.2.100.12" || asset != "mydouyin-mobile-0.2.100.12-arm64-v8a.apk" {
		t.Fatalf("latest = %q, asset = %q", latest, asset)
	}
	v1, _ := parseMobileVersion("0.2.100-mobile.9")
	v2, _ := parseMobileVersion("0.2.100.10")
	if !mobileVersionNewer(v2, v1) {
		t.Fatal("mobile revision must compare numerically")
	}
}

func TestMobileCheckUsesForkAndRejectsTVAssets(t *testing.T) {
	asset := "mydouyin-mobile-0.2.98.8-arm64-v8a.apk"
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/SHA256SUMS" {
			http.NotFound(w, r)
			return
		}
		fmt.Fprintf(w, "%s  %s\n%s  mydouyin-tv-9.9.9-arm64-v8a.apk\n", strings.Repeat("a", 64), asset, strings.Repeat("b", 64))
	}))
	t.Cleanup(srv.Close)
	old := mobileLatestBase
	mobileLatestBase = srv.URL + "/"
	t.Cleanup(func() { mobileLatestBase = old })
	c := startCore(t, Config{AppVersion: "0.2.98-mobile.7"})
	var u TVUpdate
	if st := call(t, c, "GET", "/api/v1/update?abis=arm64-v8a", nil, &u); st != 200 || !u.Newer || u.Asset != asset {
		t.Fatalf("mobile update = %+v (%d)", u, st)
	}
	if st := call(t, c, "POST", "/api/v1/update/download", map[string]string{"asset": "mydouyin-tv-9.9.9-arm64-v8a.apk"}, nil); st != 400 {
		t.Fatalf("TV asset accepted: %d", st)
	}
}
