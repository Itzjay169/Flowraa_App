/// ============================================================================
/// APP FOOTER SECTION (Astryx-Styled Bottom Navigation Bar)
/// ============================================================================
/// You can manually change, reorder, or customize the footer items, icons,
/// and labels in this file.
/// ============================================================================
library;

import 'package:flutter/material.dart';
import 'package:flowra/design_system/astryx.dart';

/// Item model representing a single tab item in the app footer.
class FooterNavItem {
  final IconData icon;
  final IconData activeIcon;
  final String label;
  final String? tooltip;

  const FooterNavItem({
    required this.icon,
    required this.activeIcon,
    required this.label,
    this.tooltip,
  });
}

/// Astryx-styled Footer widget with hairline top border and smooth active indicator pill.
class AppFooter extends StatelessWidget {
  final int currentIndex;
  final ValueChanged<int> onTabSelected;

  const AppFooter({
    super.key,
    required this.currentIndex,
    required this.onTabSelected,
  });

  // ──────────────────────────────────────────────────────────────────────────
  // ✏️ MANUAL EDIT SECTION: Change footer items, labels, and icons below:
  // ──────────────────────────────────────────────────────────────────────────
  static const List<FooterNavItem> items = [
    FooterNavItem(
      icon: Icons.home_outlined,
      activeIcon: Icons.home_rounded,
      label: 'Home',
      tooltip: 'Home Dashboard',
    ),
    FooterNavItem(
      icon: Icons.calendar_month_outlined,
      activeIcon: Icons.calendar_month_rounded,
      label: 'Timetable',
      tooltip: 'Timetable & Tasks',
    ),
    FooterNavItem(
      icon: Icons.account_balance_wallet_outlined,
      activeIcon: Icons.account_balance_wallet_rounded,
      label: 'Expenses',
      tooltip: 'Expenses & Budget',
    ),
    FooterNavItem(
      icon: Icons.bar_chart_outlined,
      activeIcon: Icons.bar_chart_rounded,
      label: 'Reports',
      tooltip: 'Reports & Analytics',
    ),
    FooterNavItem(
      icon: Icons.settings_outlined,
      activeIcon: Icons.settings_rounded,
      label: 'Settings',
      tooltip: 'Settings & Notifications',
    ),
  ];
  // ──────────────────────────────────────────────────────────────────────────

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final bottomPadding = MediaQuery.viewPaddingOf(context).bottom;

    return Container(
      decoration: BoxDecoration(
        color: ax.bgSurface,
        border: Border(
          top: BorderSide(color: ax.border, width: 1.0),
        ),
      ),
      padding: EdgeInsets.only(bottom: bottomPadding, top: 6),
      child: SizedBox(
        height: 60,
        child: Row(
          children: List.generate(items.length, (index) {
            final item = items[index];
            final isSelected = index == currentIndex;
            final fg = isSelected ? ax.accent : ax.textSecondary;

            return Expanded(
              child: Tooltip(
                message: item.tooltip ?? item.label,
                child: InkWell(
                  onTap: () => onTabSelected(index),
                  borderRadius: BorderRadius.circular(AstryxRadius.element),
                  child: Column(
                    mainAxisAlignment: MainAxisAlignment.center,
                    children: [
                      AnimatedContainer(
                        duration: AstryxMotion.fast,
                        curve: AstryxMotion.standard,
                        padding: EdgeInsets.symmetric(
                          horizontal: isSelected ? 14 : 8,
                          vertical: 4,
                        ),
                        decoration: BoxDecoration(
                          color: isSelected
                              ? ax.accentMuted
                              : Colors.transparent,
                          borderRadius:
                              BorderRadius.circular(AstryxRadius.full),
                        ),
                        child: Icon(
                          isSelected ? item.activeIcon : item.icon,
                          size: 21,
                          color: fg,
                        ),
                      ),
                      const SizedBox(height: 3),
                      Text(
                        item.label,
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight:
                              isSelected ? FontWeight.w700 : FontWeight.w500,
                          color: fg,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
            );
          }),
        ),
      ),
    );
  }
}
