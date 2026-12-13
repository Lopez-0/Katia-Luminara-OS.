# OCI deployment safety checklist

Before creating a VM:
- Use your real account and billing identity. One free account per person.
- Choose the home region carefully; Always Free A1 instances must be in the home region.
- Pick an ARM64 Ubuntu image and a shape explicitly marked Always Free eligible.
- Keep the aggregate allocation at or below 2 OCPU and 12 GB RAM.
- Keep combined boot/block volume usage within the published Always Free allowance.
- Do not click Upgrade / Upgrade to Pay As You Go. Do not create paid resources using trial credits.
- Expect a possible temporary card authorization hold; check with your bank if unsure.

Network rules:
- Allow TCP 22 only from your own source IP if practical.
- Allow TCP 80/443 only as required for HTTPS certificate issuance and service access.
- Never expose TCP 3000 or 8081 publicly. Both services bind to 127.0.0.1.
- Keep the SSH private key on the phone; never upload it to chat or source control.
- Keep `/etc/katia/katia.env` mode 600. Do not paste the token into public screenshots.

Operational limits:
- Oracle may reclaim Always Free compute instances that meet its inactivity criteria. There is no SLA.
- Check account activity and resource state regularly. Do not generate artificial traffic merely to evade provider reclamation rules.
- Back up KL-CORE and conversation data separately; cloud resources can fail or be reclaimed.
