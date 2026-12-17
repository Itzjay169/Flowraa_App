/// About the Developer & optional donation screen.
library;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/services/app_version_service.dart';
import 'package:flowra/utils/constants.dart';
import 'package:flowra/widgets/common_widgets.dart';

class DonationScreen extends StatefulWidget {
  const DonationScreen({super.key});

  @override
  State<DonationScreen> createState() => _DonationScreenState();
}

class _DonationScreenState extends State<DonationScreen> {
  int? _selectedAmount;
  final _customController = TextEditingController();
  bool _showThankYou = false;

  @override
  void dispose() {
    _customController.dispose();
    super.dispose();
  }

  int get _amount {
    if (_selectedAmount != null) return _selectedAmount!;
    return int.tryParse(_customController.text.trim()) ?? 0;
  }

  Future<void> _launchUrlHelper(String url) async {
    final uri = Uri.parse(url);
    try {
      if (await canLaunchUrl(uri)) {
        await launchUrl(uri, mode: LaunchMode.externalApplication);
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Could not open link: $e')),
        );
      }
    }
  }

  void _copyUpiId() {
    Clipboard.setData(const ClipboardData(text: AppConstants.donationUpiId));
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('UPI ID copied to clipboard: ${AppConstants.donationUpiId}'),
        behavior: SnackBarBehavior.floating,
      ),
    );
  }

  Future<void> _donate() async {
    final amount = _amount;
    if (amount <= 0) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Please select or enter an amount')),
      );
      return;
    }

    if (!AppConstants.isDonationEnabled) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
            content: Text('Donation is currently not available.')),
      );
      return;
    }

    // Build UPI link with properly encoded parameters
    final upiUrl = Uri.parse(
      'upi://pay?pa=${Uri.encodeComponent(AppConstants.donationUpiId)}'
      '&pn=${Uri.encodeComponent(AppConstants.donationUpiName)}'
      '&am=$amount'
      '&cu=INR'
      '&tn=${Uri.encodeComponent("Flowra Donation")}',
    );

    try {
      if (await canLaunchUrl(upiUrl)) {
        await launchUrl(upiUrl, mode: LaunchMode.externalApplication);
        setState(() => _showThankYou = true);
        return;
      }

      // Fallback try launchUrl directly in case query permissions differ
      try {
        final launched = await launchUrl(upiUrl, mode: LaunchMode.externalApplication);
        if (launched) {
          setState(() => _showThankYou = true);
          return;
        }
      } catch (_) {}

      if (AppConstants.donationPaymentLink.isNotEmpty) {
        // Fallback to web payment link
        await launchUrl(
          Uri.parse(AppConstants.donationPaymentLink),
          mode: LaunchMode.externalApplication,
        );
        setState(() => _showThankYou = true);
        return;
      }

      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('No UPI app found. You can copy the UPI ID below to pay directly.'),
            behavior: SnackBarBehavior.floating,
          ),
        );
      }
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(
            content: Text('No UPI app found. You can copy the UPI ID below to pay directly.'),
            behavior: SnackBarBehavior.floating,
          ),
        );
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final pinkTone = ax.tone(AstryxTone.pink);

    return Scaffold(
      appBar: AppBar(title: const Text('About the Developer')),
      body: SingleChildScrollView(
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 20),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.center,
          children: [
            // ─── 1. Developer & Company Intro Block ──────────────
            AstryxCard(
              elevation: AstryxElevation.med,
              padding: const EdgeInsets.all(20),
              child: Column(
                children: [
                  Container(
                    width: 72,
                    height: 72,
                    decoration: BoxDecoration(
                      color: ax.bgSurface,
                      borderRadius: BorderRadius.circular(18),
                      border: Border.all(
                        color: ax.accent.withValues(alpha: 0.35),
                        width: 1.5,
                      ),
                    ),
                    child: ClipRRect(
                      borderRadius: BorderRadius.circular(16),
                      child: Image.asset(
                        AppConstants.vexoraLogoPath,
                        fit: BoxFit.cover,
                        errorBuilder: (context, error, stackTrace) => Center(
                          child: Icon(
                            Icons.person_rounded,
                            size: 38,
                            color: ax.accent,
                          ),
                        ),
                      ),
                    ),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    AppConstants.developerName,
                    style: TextStyle(
                      fontSize: 22,
                      fontWeight: FontWeight.w800,
                      color: ax.textPrimary,
                    ),
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: 4),
                  Text(
                    'Lead Developer • Vexora Technology\nMade by Vexora Technology to help students',
                    style: TextStyle(
                      fontSize: 13,
                      fontWeight: FontWeight.w600,
                      color: ax.accent,
                      height: 1.4,
                    ),
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: 16),
                  Row(
                    children: [
                      Expanded(
                        child: AstryxButton(
                          label: 'GitHub',
                          icon: Icons.code_rounded,
                          variant: AstryxButtonVariant.secondary,
                          size: AstryxButtonSize.md,
                          onPressed: () =>
                              _launchUrlHelper(AppConstants.githubProfileUrl),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: AstryxButton(
                          label: 'Instagram',
                          icon: Icons.camera_alt_rounded,
                          variant: AstryxButtonVariant.secondary,
                          size: AstryxButtonSize.md,
                          customColor: const Color(0xFFE1306C),
                          onPressed: () =>
                              _launchUrlHelper(AppConstants.instagramUrl),
                        ),
                      ),
                    ],
                  ),
                ],
              ),
            ),
            const SizedBox(height: 22),

            // ─── 2. Support Section ──────────────────────────────
            AstryxCard(
              elevation: AstryxElevation.low,
              padding: const EdgeInsets.all(20),
              child: Column(
                children: [
                  Row(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      Container(
                        width: 36,
                        height: 36,
                        decoration: BoxDecoration(
                          color: pinkTone.muted,
                          shape: BoxShape.circle,
                        ),
                        child: Icon(Icons.favorite_rounded,
                            color: pinkTone.solid, size: 19),
                      ),
                      const SizedBox(width: 10),
                      Text(
                        'Support Flowra',
                        style: TextStyle(
                          fontSize: 20,
                          fontWeight: FontWeight.w800,
                          color: ax.textPrimary,
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Text(
                    'Flowra is free and 100% offline. If it helps you manage your time or money, consider supporting its development with an optional donation.',
                    style: TextStyle(
                      fontSize: 14,
                      color: ax.textSecondary,
                      height: 1.4,
                    ),
                    textAlign: TextAlign.center,
                  ),
                  const SizedBox(height: 20),

                  // Preset amounts
                  Wrap(
                    spacing: 10,
                    runSpacing: 10,
                    alignment: WrapAlignment.center,
                    children: AppConstants.donationPresets.map((amount) {
                      final isSelected = _selectedAmount == amount;
                      return GestureDetector(
                        onTap: () {
                          setState(() {
                            _selectedAmount = isSelected ? null : amount;
                            _customController.clear();
                          });
                        },
                        child: AnimatedContainer(
                          duration: AstryxMotion.fast,
                          curve: AstryxMotion.standard,
                          width: 74,
                          height: 48,
                          decoration: BoxDecoration(
                            color: isSelected ? ax.accent : ax.bgMuted,
                            borderRadius:
                                BorderRadius.circular(AstryxRadius.element),
                            border: Border.all(
                              color: isSelected ? ax.accent : ax.border,
                              width: isSelected ? 1.5 : 1.0,
                            ),
                          ),
                          child: Center(
                            child: Text(
                              '₹$amount',
                              style: TextStyle(
                                fontSize: 16,
                                fontWeight: FontWeight.w700,
                                color:
                                    isSelected ? ax.onAccent : ax.textPrimary,
                              ),
                            ),
                          ),
                        ),
                      );
                    }).toList(),
                  ),
                  const SizedBox(height: 16),

                  // Custom amount
                  TextField(
                    controller: _customController,
                    keyboardType: TextInputType.number,
                    decoration: const InputDecoration(
                      hintText: 'Custom amount',
                      prefixText: '₹ ',
                      prefixIcon: Icon(Icons.edit_rounded),
                    ),
                    style: const TextStyle(
                        fontSize: 18, fontWeight: FontWeight.w600),
                    onChanged: (_) => setState(() => _selectedAmount = null),
                  ),
                  const SizedBox(height: 18),

                  // Donate button
                  SizedBox(
                    width: double.infinity,
                    child: GestureDetector(
                      onLongPress: _copyUpiId,
                      child: PrimaryButton(
                        label: _amount > 0
                            ? 'Donate ₹$_amount'
                            : 'Select an Amount',
                        icon: Icons.favorite_rounded,
                        color: pinkTone.solid,
                        onPressed: _amount > 0 ? _donate : null,
                      ),
                    ),
                  ),
                  const SizedBox(height: 10),

                  // Copy UPI ID button
                  SizedBox(
                    width: double.infinity,
                    child: AstryxButton(
                      label: 'Copy UPI ID: ${AppConstants.donationUpiId}',
                      icon: Icons.copy_rounded,
                      variant: AstryxButtonVariant.secondary,
                      isFullWidth: true,
                      onPressed: _copyUpiId,
                    ),
                  ),
                  const SizedBox(height: 12),
                  Text(
                    'You will complete the payment in your UPI/payment app. Flowra does not store card or bank details.',
                    style: TextStyle(
                      fontSize: 12,
                      color: ax.textSecondary,
                      height: 1.4,
                    ),
                    textAlign: TextAlign.center,
                  ),
                ],
              ),
            ),

            if (_showThankYou) ...[
              const SizedBox(height: 18),
              const AstryxBanner(
                tone: AstryxTone.success,
                icon: Icons.check_circle_rounded,
                title: 'Thank you for your support! 🙏',
                description:
                    'Your donation helps keep Flowra free and ad-free.',
              ),
            ],

            const SizedBox(height: 22),

            // ─── 3. About Vexora Technology Showcase Card ─────────
            AstryxCard(
              variant: AstryxCardVariant.tinted,
              tone: AstryxTone.accent,
              elevation: AstryxElevation.low,
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Container(
                        width: 38,
                        height: 38,
                        decoration: BoxDecoration(
                          borderRadius:
                              BorderRadius.circular(AstryxRadius.element),
                          color: ax.accentMuted,
                        ),
                        child: ClipRRect(
                          borderRadius:
                              BorderRadius.circular(AstryxRadius.element),
                          child: Image.asset(
                            AppConstants.vexoraLogoPath,
                            fit: BoxFit.cover,
                            errorBuilder: (_, __, ___) => Icon(
                              Icons.business_rounded,
                              color: ax.accent,
                              size: 22,
                            ),
                          ),
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: Column(
                          crossAxisAlignment: CrossAxisAlignment.start,
                          children: [
                            Text(
                              'About Vexora Technology',
                              style: TextStyle(
                                fontSize: 17,
                                fontWeight: FontWeight.w800,
                                color: ax.textPrimary,
                              ),
                            ),
                            Text(
                              'Innovating Today. Building Tomorrow.',
                              style: TextStyle(
                                fontSize: 12,
                                color: ax.textSecondary,
                                fontWeight: FontWeight.w500,
                              ),
                            ),
                          ],
                        ),
                      ),
                    ],
                  ),
                  const SizedBox(height: 14),
                  Text(
                    AppConstants.companyAbout,
                    style: TextStyle(
                      fontSize: 13,
                      color: ax.textPrimary,
                      height: 1.5,
                    ),
                  ),
                  const SizedBox(height: 14),
                  const Center(
                    child: AstryxBadge(
                      label:
                          'Vexora Technology — Innovating Today. Building Tomorrow.',
                      tone: AstryxTone.accent,
                    ),
                  ),
                ],
              ),
            ),

            const SizedBox(height: 24),

            // ─── 4. Footer ────────────────────────────────────────
            const AstryxDivider(),
            const SizedBox(height: 16),
            FutureBuilder<String>(
              future: AppVersionService.getFullVersionString(),
              initialData: AppVersionService.currentVersionString,
              builder: (context, snapshot) {
                final ver =
                    snapshot.data ?? AppVersionService.currentVersionString;
                return Text(
                  'Flowra • $ver',
                  style: TextStyle(
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                    color: ax.textSecondary,
                  ),
                  textAlign: TextAlign.center,
                );
              },
            ),
            const SizedBox(height: 6),
            Text(
              AppConstants.copyrightClaim,
              style: TextStyle(
                fontSize: 13,
                fontWeight: FontWeight.w600,
                color: ax.textSecondary,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 6),
            Text(
              'Made with ❤️ in India',
              style: TextStyle(fontSize: 12, color: ax.textSecondary),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 6),
            Text(
              'If Flowra helps you, consider supporting its development by some donation',
              style: TextStyle(
                fontSize: 12,
                color: ax.textSecondary,
                fontStyle: FontStyle.italic,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 24),
          ],
        ),
      ),
    );
  }
}
