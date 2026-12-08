package core

import (
	"context"
	"fmt"
	"net/http"
	"strconv"
	"strings"
)

// Mobile builds use this fork's signed APKs, never the upstream TV release.
var mobileLatestBase = "https://github.com/dustweb/MyDouyin/releases/latest/download/"
var mobileReleaseRoot = "https://github.com/dustweb/MyDouyin/releases/download/"

func isMobileBuild(version string) bool {
	return strings.Contains(version, "-mobile.")
}

func parseMobileVersion(s string) ([4]int, bool) {
	var v [4]int
	s = strings.Replace(strings.TrimSpace(s), "-mobile.", ".", 1)
	parts := strings.Split(s, ".")
	if len(parts) != 4 {
		return v, false
	}
	for i, p := range parts {
		n, err := strconv.Atoi(p)
		if err != nil || n < 0 || strconv.Itoa(n) != p {
			return v, false
		}
		v[i] = n
	}
	return v, true
}

func mobileVersionNewer(a, b [4]int) bool {
	for i := range a {
		if a[i] != b[i] {
			return a[i] > b[i]
		}
	}
	return false
}

func mobileAssetVersion(name string) (string, bool) {
	rest, ok := strings.CutPrefix(name, "mydouyin-mobile-")
	if !ok {
		return "", false
	}
	ver, ok := strings.CutSuffix(rest, "-arm64-v8a.apk")
	if !ok || strings.Contains(ver, "-") {
		return "", false
	}
	_, ok = parseMobileVersion(ver)
	return ver, ok
}

func latestMobileAsset(sums map[string]string) (string, string) {
	var newest [4]int
	version, asset := "", ""
	for name := range sums {
		ver, ok := mobileAssetVersion(name)
		if !ok {
			continue
		}
		v, _ := parseMobileVersion(ver)
		if asset == "" || mobileVersionNewer(v, newest) {
			newest, version, asset = v, ver, name
		}
	}
	return version, asset
}

func (c *Core) checkMobileUpdate(ctx context.Context, r *http.Request) (any, error) {
	current := strings.Replace(c.cfg.AppVersion, "-mobile.", ".", 1)
	cur, ok := parseMobileVersion(current)
	if !ok {
		return nil, ErrUpstream(fmt.Errorf("无法识别手机版版本"))
	}
	resp, err := releaseGetFrom(ctx, mobileLatestBase, "SHA256SUMS")
	if err != nil {
		return nil, ErrUpstream(fmt.Errorf("无法连接手机版更新仓库：%w", err))
	}
	sums := parseSums(resp.Body)
	resp.Body.Close()
	latest, asset := latestMobileAsset(sums)
	if asset == "" {
		return nil, ErrUpstream(fmt.Errorf("手机版发布中没有 ARM64 安装包"))
	}
	ver, _ := parseMobileVersion(latest)
	out := TVUpdate{Current: current, Latest: latest, Newer: mobileVersionNewer(ver, cur)}
	allowed := false
	for _, abi := range strings.Split(r.URL.Query().Get("abis"), ",") {
		if strings.TrimSpace(abi) == "arm64-v8a" {
			allowed = true
		}
	}
	if out.Newer && allowed {
		out.Asset = asset
		out.Notes = "MyDouyin Mobile 自用仓库正式签名版"
	}
	c.update.mu.Lock()
	c.update.sums = map[string]string{asset: sums[asset]}
	c.update.mu.Unlock()
	return out, nil
}
